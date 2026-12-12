package br.app.contacerta.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Lançamento (data-model.md › Lançamento). `data` em epochDay; `entrada`, `saida`, `transfEntrada` e `transfSaida`
 * em centavos (≥ 0). `tipo` é derivado na gravação (regra L1); `ehTransferencia` é materializado pela regra T1
 * (FR-008); `descricaoNorm` serve à busca sem acentos (FR-010); `dedupeKey` vem da regra I3. Forma, modalidade e
 * parcela guardam o nome do enum (spec 006).
 */
@Entity(
    tableName = "lancamentos",
    indices = [
        Index("deleted_at", "data"),
        Index("conta_id", "data"),
        Index("categoria_id", "data"),
        Index("descricao_norm"),
        Index("transferencia_id"),
        Index("dedupe_key"),
        Index("parcelamento_id"),
        Index("serie_id"),
    ],
)
data class LancamentoEntity(
    @PrimaryKey val id: String,
    val data: Int,
    val tipo: String,
    @ColumnInfo(name = "conta_id") val contaId: String,
    @ColumnInfo(name = "conta_vinculada_id") val contaVinculadaId: String?,
    val descricao: String,
    @ColumnInfo(name = "descricao_norm") val descricaoNorm: String,
    @ColumnInfo(name = "categoria_id") val categoriaId: String,
    @ColumnInfo(name = "subcategoria_id") val subcategoriaId: String?,
    @ColumnInfo(name = "grupo_id") val grupoId: String,
    val entrada: Long,
    val saida: Long,
    @ColumnInfo(name = "transf_entrada") val transfEntrada: Long,
    @ColumnInfo(name = "transf_saida") val transfSaida: Long,
    val observacao: String?,
    val origem: String,
    @ColumnInfo(name = "importacao_id") val importacaoId: String?,
    @ColumnInfo(name = "transferencia_id") val transferenciaId: String?,
    @ColumnInfo(name = "eh_transferencia") val ehTransferencia: Boolean,
    @ColumnInfo(name = "dedupe_key") val dedupeKey: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    @ColumnInfo(name = "device_id") val deviceId: String,
    val dirty: Boolean = true,
    @ColumnInfo(name = "server_revision") val serverRevision: Long? = null,
    @ColumnInfo(name = "repetir_dia") val repetirDia: Int? = null,
    val forma: String? = null,
    val modalidade: String? = null,
    @ColumnInfo(name = "parcelamento_id") val parcelamentoId: String? = null,
    val parcela: Int? = null,
    val parcelas: Int? = null,
    /** Último dia da repetição, em dias desde 1970 (spec 014); `null` repete sem fim. */
    @ColumnInfo(name = "repetir_ate") val repetirAte: Int? = null,
    /** Liga os meses de uma repetição (spec 021); `null` fora de uma série. */
    @ColumnInfo(name = "serie_id") val serieId: String? = null,
)
