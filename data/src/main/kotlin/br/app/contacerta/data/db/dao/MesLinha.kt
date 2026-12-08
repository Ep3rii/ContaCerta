package br.app.contacerta.data.db.dao

/** Totais de um mês (1–12). */
data class MesLinha(
    val mes: Int,
    val receitas: Long,
    val despesas: Long,
)
