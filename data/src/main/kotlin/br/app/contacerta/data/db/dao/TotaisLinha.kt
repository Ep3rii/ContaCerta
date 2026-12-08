package br.app.contacerta.data.db.dao

/** Totais do rodapé calculados em SQL (centavos). */
data class TotaisLinha(
    val quantidade: Int,
    val entradas: Long,
    val saidas: Long,
)
