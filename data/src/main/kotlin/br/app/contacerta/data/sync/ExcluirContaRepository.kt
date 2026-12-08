package br.app.contacerta.data.sync

import br.app.contacerta.data.repo.ApagarDadosLocais
import timber.log.Timber
import java.io.IOException

/**
 * "Excluir minha conta" (FR-035, US8-4, contracts/edge-functions.md): chama a Edge Function `delete-account`
 * e só depois da resposta 200 apaga os dados deste aparelho.
 */
class ExcluirContaRepository(
    private val provedor: ProvedorAuth,
    private val apagarDadosLocais: ApagarDadosLocais,
) {
    /** Exclui a conta; a tela já fez a dupla confirmação. */
    suspend fun excluir(): ResultadoExclusao =
        try {
            provedor.excluirConta()
            apagarDadosLocais.apagar()
            ResultadoExclusao.EXCLUIDA
        } catch (e: SessaoExpiradaException) {
            Timber.w(e, "Exclusão de conta: sessão expirada")
            ResultadoExclusao.SESSAO_EXPIRADA
        } catch (e: FalhaRemotaException) {
            Timber.w(e, "Exclusão de conta: falha remota")
            ResultadoExclusao.FALHA
        } catch (e: IOException) {
            Timber.w(e, "Exclusão de conta: sem rede")
            ResultadoExclusao.SEM_REDE
        }
}
