package br.app.contacerta.data.repo

/** Formatos de exportação (FR-024). */
enum class FormatoExportacao(
    val extensao: String,
    val tipoMime: String,
) {
    CSV("csv", "text/csv"),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
}
