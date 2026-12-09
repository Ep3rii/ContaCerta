package br.app.contacerta.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Entidades Room (data-model.md). Todas as sincronizáveis têm os campos de data-model.md › Convenções:
// created_at, updated_at, deleted_at (tombstone), device_id, dirty e server_revision.
// Datas de lançamento em epochDay (Int); valores em centavos (Long).

/**
 * Conta financeira (data-model.md › Conta). `tipo` guarda o nome de `TipoConta` (FR-013); `saldoInicial` em centavos,
 * pode ser negativo; `cor` em ARGB; `nomeNorm` é único entre contas não excluídas (FR-030a).
 */
@Entity(tableName = "contas", indices = [Index("nome_norm")])
data class ContaEntity(
    @PrimaryKey val id: String,
    val nome: String,
    @ColumnInfo(name = "nome_norm") val nomeNorm: String,
    val tipo: String,
    @ColumnInfo(name = "saldo_inicial") val saldoInicial: Long,
    val cor: Int,
    val icone: String,
    val arquivada: Boolean,
    val ordem: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    @ColumnInfo(name = "device_id") val deviceId: String,
    val dirty: Boolean = true,
    @ColumnInfo(name = "server_revision") val serverRevision: Long? = null,
    @ColumnInfo(name = "dia_fechamento") val diaFechamento: Int? = null,
    @ColumnInfo(name = "dia_vencimento") val diaVencimento: Int? = null,
)
