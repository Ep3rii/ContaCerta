package br.app.contacerta.domain.importacao

/**
 * Linha que ficou de fora da importação (spec 011), com o texto original da data e do valor e um [rascunho] com o
 * resto já interpretado (descrição, conta, categoria…), para a pessoa corrigir só o que faltou.
 */
data class LinhaComProblema(
    val aba: String,
    val numero: Int,
    val motivo: MotivoProblema,
    val textoData: String,
    val textoValor: String,
    val rascunho: LinhaImportada,
) {
    /** Identifica a linha entre leituras do mesmo arquivo. */
    val chave: String get() = "$aba#$numero"
}
