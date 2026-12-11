package br.app.contacerta.data.files

/** Formatos do relatório completo (spec 014, US4). */
enum class FormatoRelatorio(
    val tipoMime: String,
    val extensao: String,
) {
    PDF("application/pdf", "pdf"),
    XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx"),
}
