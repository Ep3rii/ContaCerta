package br.app.contacerta.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Subcategoria de uma categoria (data-model.md › Subcategoria); `nomeNorm` é único dentro da categoria (FR-030a). */
@Entity(tableName = "subcategorias", indices = [Index("categoria_id", "nome_norm")])
data class SubcategoriaEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "categoria_id") val categoriaId: String,
    val nome: String,
    @ColumnInfo(name = "nome_norm") val nomeNorm: String,
    val arquivada: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    @ColumnInfo(name = "device_id") val deviceId: String,
    val dirty: Boolean = true,
    @ColumnInfo(name = "server_revision") val serverRevision: Long? = null,
)
