package br.app.contacerta.data.db.dao

/** Total de despesas por um id (grupo ou subcategoria; nulo = sem subcategoria). */
data class TotalPorIdLinha(
    val id: String?,
    val valor: Long,
)
