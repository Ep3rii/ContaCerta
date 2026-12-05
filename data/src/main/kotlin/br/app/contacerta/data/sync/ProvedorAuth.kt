package br.app.contacerta.data.sync

import kotlinx.coroutines.flow.Flow
import java.io.IOException

/** Estado da sessão na nuvem. */
sealed interface SessaoNuvem {
    /** Lendo a sessão salva. */
    data object Carregando : SessaoNuvem

    /** Sem conta: o app funciona só no aparelho. */
    data object Desconectado : SessaoNuvem

    /** Conta ativa; [email] é exibido só na tela "Conta e sincronização". */
    data class Conectado(
        val userId: String,
        val email: String?,
    ) : SessaoNuvem
}

/** O código digitado está errado ou expirou (FR-028). */
class CodigoInvalidoException : IOException("Código inválido ou expirado")

/** O servidor recusou novos envios de código por enquanto. */
class LimiteDeEnvioException : IOException("Limite de envios atingido")

/**
 * Operações de login na nuvem. A implementação real é [SupabaseProvedorAuth]; os testes usam um provedor
 * falso. Falta de rede chega como `IOException`.
 */
interface ProvedorAuth {
    /** `false` quando o build não tem nuvem configurada. */
    val disponivel: Boolean

    /** Sessão atual, atualizada a cada login, renovação ou saída. */
    val sessao: Flow<SessaoNuvem>

    /** Envia o código de 6 dígitos para [email] (cria a conta se ainda não existir). */
    suspend fun enviarCodigo(email: String)

    /** Confere o [codigo]. @throws CodigoInvalidoException se estiver errado ou expirado. */
    suspend fun verificarCodigo(
        email: String,
        codigo: String,
    )

    /** Entra com o ID token do Google; [nonceBruto] é o valor cujo SHA-256 foi enviado ao Google. */
    suspend fun entrarComGoogle(
        idToken: String,
        nonceBruto: String,
    )

    /** Encerra a sessão; sem rede, ao menos apaga a sessão deste aparelho. */
    suspend fun sair()

    /** Apaga só a sessão deste aparelho, sem chamar a nuvem (FR-035a). */
    suspend fun encerrarSessaoLocal()

    /**
     * Exclui a conta e todos os dados na nuvem (Edge Function `delete-account`, FR-035).
     * @throws SessaoExpiradaException sem sessão válida; `IOException` sem rede; [FalhaRemotaException] se falhar.
     */
    suspend fun excluirConta()
}
