package br.app.contacerta.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Resultado de cada ciclo de sincronização (data-model.md › SyncLog), no máximo 50 linhas. Guarda só o
 * código técnico do erro — nunca descrições, valores, nomes ou e-mail (FR-036).
 */
@Entity(tableName = "sync_log")
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val instante: Long,
    val resultado: String,
    @ColumnInfo(name = "codigo_erro") val codigoErro: String? = null,
)
