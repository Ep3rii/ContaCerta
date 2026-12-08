package br.app.contacerta.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Categoria (data-model.md › Categoria). `tipo` guarda o nome de `TipoCategoria` e filtra o formulário (FR-014a);
 * `grupoPadraoId` pré-seleciona o grupo no lançamento (US5-4); `nomeNorm` é único por usuário (FR-030a).
 */
@Entity(tableName = "categorias", indices = [Index("nome_norm")])
data class CategoriaEntity(
    @PrimaryKey val id: String,
    val nome: String,
    @ColumnInfo(name = "nome_norm") val nomeNorm: String,
    val tipo: String,
    @ColumnInfo(name = "grupo_padrao_id") val grupoPadraoId: String?,
    val arquivada: Boolean,
    val ordem: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    @ColumnInfo(name = "device_id") val deviceId: String,
    val dirty: Boolean = true,
    @ColumnInfo(name = "server_revision") val serverRevision: Long? = null,
)
