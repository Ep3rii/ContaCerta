package br.app.contacerta.data.db.dao

import androidx.room.ColumnInfo

/** Movimento de uma conta no período (regra C1), em centavos. */
data class ResumoContaLinha(
    @ColumnInfo(name = "conta_id") val contaId: String,
    val entradas: Long,
    val saidas: Long,
    val recebidas: Long,
    val enviadas: Long,
    val quantidade: Int,
)
