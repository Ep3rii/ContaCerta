package br.app.contacerta.data.db.dao

/** Lançamentos excluídos no mesmo minuto; [instante] é o da última exclusão (epoch ms), com um deles como exemplo. */
data class ExclusaoLinha(
    val instante: Long,
    val quantidade: Int,
    val exemplo: String,
)
