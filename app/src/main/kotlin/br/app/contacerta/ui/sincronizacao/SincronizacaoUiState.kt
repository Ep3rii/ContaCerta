package br.app.contacerta.ui.sincronizacao

import br.app.contacerta.data.arquivonuvem.ErroVinculo
import br.app.contacerta.data.arquivonuvem.VinculoNuvem

/** Estado da tela de sincronização por arquivo (spec 002). */
data class SincronizacaoUiState(
    val carregando: Boolean = true,
    /** Uma ação pedida pela pessoa está em andamento. */
    val ocupado: Boolean = false,
    /** O arquivo está sendo lido ou gravado, inclusive sem a pessoa pedir. */
    val emAndamento: Boolean = false,
    /** Há alterações deste aparelho que ainda não foram para o arquivo. */
    val temAlteracoes: Boolean = false,
    val vinculo: VinculoNuvem? = null,
    /** Falha da última ação pedida pela pessoa. */
    val falha: ErroSincronizacao? = null,
    /** Arquivo existente já escolhido, à espera da senha. */
    val arquivoEscolhido: String? = null,
    val senhaIncorreta: Boolean = false,
) {
    /** A falha da ação ou, sem ela, o problema que ficou registrado e pede uma ação da pessoa. */
    val erro: ErroSincronizacao?
        get() =
            falha ?: when (vinculo?.erro) {
                ErroVinculo.SEM_ACESSO -> ErroSincronizacao.SEM_ACESSO
                ErroVinculo.NAO_RECONHECIDO -> ErroSincronizacao.NAO_RECONHECIDO
                ErroVinculo.SENHA -> ErroSincronizacao.SENHA_TROCADA
                ErroVinculo.EXCLUSAO_EM_MASSA -> ErroSincronizacao.EXCLUSAO_EM_MASSA
                ErroVinculo.FALHA, null -> null
            }

    val situacao: SituacaoSincronizacao
        get() =
            when {
                ocupado || emAndamento -> SituacaoSincronizacao.SINCRONIZANDO
                vinculo?.erro != null && vinculo.erro != ErroVinculo.FALHA -> SituacaoSincronizacao.ERRO
                temAlteracoes || vinculo?.gravacaoPendente == true || vinculo?.erro != null -> SituacaoSincronizacao.PENDENTE
                else -> SituacaoSincronizacao.SINCRONIZADO
            }
}
