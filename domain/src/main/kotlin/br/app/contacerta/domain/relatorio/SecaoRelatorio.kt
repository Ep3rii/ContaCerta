package br.app.contacerta.domain.relatorio

/** Uma parte do relatório exportado: vira uma tabela no PDF e uma aba na planilha. */
data class SecaoRelatorio(
    val titulo: String,
    val colunas: List<String>,
    val linhas: List<List<CelulaRelatorio>>,
)
