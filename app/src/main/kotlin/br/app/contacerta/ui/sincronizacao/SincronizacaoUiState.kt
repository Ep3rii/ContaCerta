package br.app.contacerta.ui.sincronizacao

import br.app.contacerta.data.arquivonuvem.VinculoNuvem

/** Estado da tela de sincronização por arquivo (spec 002). */
data class SincronizacaoUiState(
    val carregando: Boolean = true,
    val ocupado: Boolean = false,
    val vinculo: VinculoNuvem? = null,
    val erro: ErroSincronizacao? = null,
    /** Arquivo existente já escolhido, à espera da senha. */
    val arquivoEscolhido: String? = null,
    val senhaIncorreta: Boolean = false,
)
