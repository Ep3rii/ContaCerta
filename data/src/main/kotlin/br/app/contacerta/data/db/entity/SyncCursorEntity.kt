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
