package br.app.contacerta.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Grupo de classificação (data-model.md › Grupo). `faixa` guarda o nome de `FaixaRegra` usada na regra 50/30/20
 * (FR-015, regra M1); `arquivado` segue FR-016; `nomeNorm` é único por usuário (FR-030a).
 */
@Entity(tableName = "grupos", indices = [Index("nome_norm")])
data class GrupoEntity(
    @PrimaryKey val id: String,
    val nome: String,
    @ColumnInfo(name = "nome_norm") val nomeNorm: String,
    val faixa: String,
    val arquivado: Boolean,
    val ordem: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    @ColumnInfo(name = "device_id") val deviceId: String,
    val dirty: Boolean = true,
    @ColumnInfo(name = "server_revision") val serverRevision: Long? = null,
)
