package br.app.contacerta.data.sync

import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.data.repo.ApagarDadosLocais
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
            RegistroDeEventos.aviso("exclusao_conta_sessao_expirada", e)
            ResultadoExclusao.SESSAO_EXPIRADA
        } catch (e: FalhaRemotaException) {
            RegistroDeEventos.aviso("exclusao_conta_falha_remota", e)
            ResultadoExclusao.FALHA
        } catch (e: IOException) {
            RegistroDeEventos.aviso("exclusao_conta_sem_rede", e)
            ResultadoExclusao.SEM_REDE
        }
}
