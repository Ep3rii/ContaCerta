package br.app.contacerta.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Maior `revision` já aplicada de cada tabela sincronizável (data-model.md › SyncCursor). Nunca sincronizado. */
@Entity(tableName = "sync_cursor")
data class SyncCursorEntity(
    @PrimaryKey val tabela: String,
    @ColumnInfo(name = "ultima_revision") val ultimaRevision: Long,
)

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
