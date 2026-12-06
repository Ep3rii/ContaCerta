package br.app.contacerta.data.sync

import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.domain.repo.PreferenciasRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom

/** Motivo de uma falha de login, para a mensagem da tela (nunca bloqueia o uso local — FR-028). */
enum class ErroAuth {
    EMAIL_INVALIDO,
    CODIGO_FORMATO,
    CODIGO_INVALIDO,
    AGUARDE_REENVIO,
    LIMITE_ENVIOS,
    SEM_REDE,
    INDISPONIVEL,
}

/** Resultado de uma operação de login. */
sealed interface ResultadoAuth {
    /** Deu certo. */
    data object Ok : ResultadoAuth

    /** Falhou por [erro]. */
    data class Erro(
        val erro: ErroAuth,
    ) : ResultadoAuth
}

/** Par de nonce do login com Google: o [hash] (SHA-256 hex) vai ao Google; o [bruto], ao Supabase. */
data class NonceGoogle(
    val bruto: String,
    val hash: String,
)

/**
 * Login na nuvem e saída (US7, FR-028, contracts/sync-protocol.md):
 * - e-mail → código de 6 dígitos, que pode ser reenviado depois de [ESPERA_REENVIO_MS];
 * - Google por ID token com nonce (desativado se o build não tiver o client ID);
 * - todo login marca os dados locais para envio e zera os cursores (regra de primeiro login);
 * - sair mantendo os dados apaga sessão e cursores; apagando, também esvazia o banco local.
 */
class AuthRepository(
    private val provedor: ProvedorAuth,
    private val db: ContaCertaDatabase,
    private val preferencias: PreferenciasRepository,
    /** `true` se o build tem o client ID do Google. */
    val googleDisponivel: Boolean,
    private val agora: () -> Long = System::currentTimeMillis,
) {
    private var ultimoEnvio: Long? = null

    /** `false` quando o build não tem nuvem configurada. */
    val nuvemDisponivel: Boolean get() = provedor.disponivel

    /** Sessão atual. */
    val sessao: Flow<SessaoNuvem> get() = provedor.sessao

    /** Segundos até poder reenviar o código (0 = já pode). */
    fun segundosParaReenviar(): Int {
        val desde = ultimoEnvio ?: return 0
        val restante = ESPERA_REENVIO_MS - (agora() - desde)
        return if (restante <= 0) 0 else ((restante + MS_POR_S - 1) / MS_POR_S).toInt()
    }

    /** Envia (ou reenvia) o código de 6 dígitos para [email]. */
    suspend fun enviarCodigo(email: String): ResultadoAuth {
        val limpo = email.trim()
        return when {
            !EMAIL.matches(limpo) -> ResultadoAuth.Erro(ErroAuth.EMAIL_INVALIDO)
            segundosParaReenviar() > 0 -> ResultadoAuth.Erro(ErroAuth.AGUARDE_REENVIO)
            else ->
                executar {
                    provedor.enviarCodigo(limpo)
                    ultimoEnvio = agora()
                }
        }
    }

    /** Confere o código; se certo, prepara o primeiro ciclo de sincronização. */
    suspend fun verificarCodigo(
        email: String,
        codigo: String,
    ): ResultadoAuth {
        val digitos = codigo.trim()
        if (!CODIGO.matches(digitos)) return ResultadoAuth.Erro(ErroAuth.CODIGO_FORMATO)
        return executar {
            provedor.verificarCodigo(email.trim(), digitos)
            ultimoEnvio = null
            aposLogin()
        }
    }

    /** Novo nonce para o pedido de credencial do Google. */
    fun novoNonce(): NonceGoogle {
        val bytes = ByteArray(TAMANHO_NONCE).also { SecureRandom().nextBytes(it) }
        val bruto = bytes.joinToString("") { "%02x".format(it) }
        val hash = MessageDigest.getInstance("SHA-256").digest(bruto.toByteArray()).joinToString("") { "%02x".format(it) }
        return NonceGoogle(bruto, hash)
    }

    /** Entra com o ID token do Google obtido pelo Credential Manager. */
    suspend fun entrarComGoogle(
        idToken: String,
        nonce: NonceGoogle,
    ): ResultadoAuth {
        if (!googleDisponivel) return ResultadoAuth.Erro(ErroAuth.INDISPONIVEL)
        return executar {
            provedor.entrarComGoogle(idToken, nonce.bruto)
            aposLogin()
        }
    }

    /** Sai da conta (US7-6). Com [apagarDados], o banco local é esvaziado e o app volta à primeira abertura. */
    suspend fun sair(apagarDados: Boolean) {
        provedor.sair()
        db.syncDao().limparCursores()
        if (apagarDados) {
            withContext(Dispatchers.IO) { db.clearAllTables() }
            preferencias.atualizar { it.copy(primeiraAberturaConcluida = false) }
        }
    }

    private suspend fun aposLogin() {
        db.syncDao().limparCursores()
        db.syncDao().marcarTudoParaEnvio()
    }

    private suspend fun executar(bloco: suspend () -> Unit): ResultadoAuth =
        try {
            if (!provedor.disponivel) {
                ResultadoAuth.Erro(ErroAuth.INDISPONIVEL)
            } else {
                bloco()
                ResultadoAuth.Ok
            }
        } catch (e: CodigoInvalidoException) {
            Timber.i(e, "Login: código recusado")
            ResultadoAuth.Erro(ErroAuth.CODIGO_INVALIDO)
        } catch (e: LimiteDeEnvioException) {
            Timber.i(e, "Login: limite de envios")
            ResultadoAuth.Erro(ErroAuth.LIMITE_ENVIOS)
        } catch (e: FalhaRemotaException) {
            Timber.w(e, "Login: falha remota")
            ResultadoAuth.Erro(ErroAuth.INDISPONIVEL)
        } catch (e: IOException) {
            Timber.w(e, "Login: sem rede")
            ResultadoAuth.Erro(ErroAuth.SEM_REDE)
        }

    companion object {
        /** Espera mínima para reenviar o código (FR-028). */
        const val ESPERA_REENVIO_MS = 60_000L
        private const val MS_POR_S = 1_000L
        private const val TAMANHO_NONCE = 32
        private val EMAIL = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")
        private val CODIGO = Regex("""^\d{6}$""")
    }
}
