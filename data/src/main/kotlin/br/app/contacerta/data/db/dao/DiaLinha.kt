package br.app.contacerta.data.db.dao

/** Totais de um dia ([data] em epochDay), em centavos. */
data class DiaLinha(
    val data: Int,
    val receitas: Long,
    val despesas: Long,
)
