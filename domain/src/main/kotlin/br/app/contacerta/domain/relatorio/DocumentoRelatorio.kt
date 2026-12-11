package br.app.contacerta.domain.relatorio

/** O relatório completo pronto para exportar (spec 014, US4): os mesmos números da tela, em seções. */
data class DocumentoRelatorio(
    val titulo: String,
    val subtitulo: String,
    val secoes: List<SecaoRelatorio>,
)
