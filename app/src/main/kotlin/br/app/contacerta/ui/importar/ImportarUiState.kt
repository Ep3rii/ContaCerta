package br.app.contacerta.ui.importar

import br.app.contacerta.domain.importacao.ImportacaoRegistrada

/** Estado da tela de importação. */
data class ImportarUiState(
    val etapa: EtapaImportacao = EtapaImportacao.Inicio,
    /** Última importação, se puder ser desfeita (FR-023a). */
    val desfazivel: ImportacaoRegistrada? = null,
    val confirmandoDesfazer: Boolean = false,
    /** Mensagem rápida (importação desfeita ou falha ao desfazer). */
    val aviso: AvisoImportacao? = null,
)
