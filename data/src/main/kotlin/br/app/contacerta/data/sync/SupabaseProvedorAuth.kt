package br.app.contacerta.data.sync

import br.app.contacerta.data.log.RegistroDeEventos
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.OtpVerifyResult
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.functions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.IOException

/** [ProvedorAuth] sobre o Supabase Auth: OTP por e-mail (6 dígitos, sem link) e ID token do Google. */
class SupabaseProvedorAuth(
    private val nuvem: NuvemSupabase,
) : ProvedorAuth {
    override val disponivel: Boolean get() = nuvem.cliente != null

    override val sessao: Flow<SessaoNuvem>
        get() =
            nuvem.cliente?.auth?.sessionStatus?.map { status ->
                when (status) {
                    is SessionStatus.Authenticated ->
                        status.session.user
                            ?.let { SessaoNuvem.Conectado(it.id, it.email) } ?: SessaoNuvem.Carregando
                    // Falha ao renovar (ex.: sem rede): a sessão continua salva e é tentada de novo depois.
                    is SessionStatus.RefreshFailure -> SessaoNuvem.Carregando
                    SessionStatus.Initializing -> SessaoNuvem.Carregando
                    is SessionStatus.NotAuthenticated -> SessaoNuvem.Desconectado
                }
            } ?: flowOf(SessaoNuvem.Desconectado)

    override suspend fun enviarCodigo(email: String): Unit =
        comAuth { auth ->
            auth.signInWith(OTP) {
                this.email = email
                createUser = true
            }
        }

    override suspend fun verificarCodigo(
        email: String,
        codigo: String,
    ): Unit =
        comAuth { auth ->
            val resultado = auth.verifyEmailOtp(OtpType.Email.EMAIL, email, codigo)
            if (resultado !is OtpVerifyResult.Authenticated) throw CodigoInvalidoException()
        }

    override suspend fun entrarComGoogle(
        idToken: String,
        nonceBruto: String,
    ): Unit =
        comAuth { auth ->
            auth.signInWith(IDToken) {
                this.idToken = idToken
                provider = Google
                nonce = nonceBruto
            }
        }

    override suspend fun sair() {
        val auth = nuvem.cliente?.auth ?: return
        try {
            auth.signOut()
        } catch (e: IOException) {
            RegistroDeEventos.aviso("saida_sem_rede_sessao_local_apagada", e)
            auth.clearSession()
        } catch (e: RestException) {
            RegistroDeEventos.aviso("saida_recusada_pelo_servidor_sessao_local_apagada", e)
            auth.clearSession()
        }
    }

    override suspend fun encerrarSessaoLocal() {
        nuvem.cliente?.auth?.clearSession()
    }

    override suspend fun excluirConta() {
        val cliente = nuvem.cliente ?: throw FalhaRemotaException(RemotoSupabase.CODIGO_SEM_NUVEM)
        if (cliente.auth.currentSessionOrNull() == null) throw SessaoExpiradaException()
        try {
            cliente.functions.invoke("delete-account", buildJsonObject { put("confirmacao", "EXCLUIR") })
        } catch (e: RestException) {
            throw if (e.statusCode == HTTP_NAO_AUTORIZADO) SessaoExpiradaException() else FalhaRemotaException("EXCLUIR_${e.statusCode}", e)
        }
        cliente.auth.clearSession()
    }

    private suspend fun comAuth(bloco: suspend (io.github.jan.supabase.auth.Auth) -> Unit) {
        val auth = nuvem.cliente?.auth ?: throw FalhaRemotaException(RemotoSupabase.CODIGO_SEM_NUVEM)
        try {
            bloco(auth)
        } catch (e: AuthRestException) {
            throw traduzir(e)
        }
    }

    private fun traduzir(e: AuthRestException): IOException {
        val codigo = e.error
        return when {
            e.statusCode == HTTP_LIMITE || codigo.contains("rate_limit") -> LimiteDeEnvioException()
            codigo.contains("otp") || codigo.contains("token") || e.statusCode == HTTP_PROIBIDO ->
                CodigoInvalidoException()
            else -> FalhaRemotaException("AUTH_$codigo", e)
        }
    }

    private companion object {
        const val HTTP_LIMITE = 429
        const val HTTP_PROIBIDO = 403
        const val HTTP_NAO_AUTORIZADO = 401
    }
}
