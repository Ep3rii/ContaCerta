package br.app.contacerta.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Linha única (id = 1) com as metas 50/30/20 e os nomes das faixas (data-model.md › Configurações sincronizadas). */
@Entity(tableName = "config_usuario")
data class ConfigUsuarioEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "meta_necessidades_pct") val metaNecessidadesPct: Int,
    @ColumnInfo(name = "meta_desejos_pct") val metaDesejosPct: Int,
    @ColumnInfo(name = "meta_futuro_pct") val metaFuturoPct: Int,
    @ColumnInfo(name = "nome_necessidades") val nomeNecessidades: String? = null,
    @ColumnInfo(name = "nome_desejos") val nomeDesejos: String? = null,
    @ColumnInfo(name = "nome_futuro") val nomeFuturo: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    @ColumnInfo(name = "device_id") val deviceId: String,
    val dirty: Boolean = true,
    @ColumnInfo(name = "server_revision") val serverRevision: Long? = null,
)
