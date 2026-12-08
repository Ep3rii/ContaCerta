package br.app.contacerta.data.db.dao

/** Linha do resumo do período (centavos). */
data class ResumoLinha(
    val receitas: Long,
    val despesas: Long,
    val transferido: Long,
    val quantidade: Int,
)
