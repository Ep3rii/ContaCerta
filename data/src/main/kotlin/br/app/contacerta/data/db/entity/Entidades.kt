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
)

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

/**
 * Lançamento (data-model.md › Lançamento). `data` em epochDay; `entrada`, `saida`, `transfEntrada` e `transfSaida`
 * em centavos (≥ 0). `tipo` é derivado na gravação (regra L1); `ehTransferencia` é materializado pela regra T1
 * (FR-008); `descricaoNorm` serve à busca sem acentos (FR-010); `dedupeKey` vem da regra I3.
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
)

/** Linha única (id = 1) com as metas 50/30/20 (data-model.md › Configurações sincronizadas). */
@Entity(tableName = "config_usuario")
data class ConfigUsuarioEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "meta_necessidades_pct") val metaNecessidadesPct: Int,
    @ColumnInfo(name = "meta_desejos_pct") val metaDesejosPct: Int,
    @ColumnInfo(name = "meta_futuro_pct") val metaFuturoPct: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    @ColumnInfo(name = "device_id") val deviceId: String,
    val dirty: Boolean = true,
    @ColumnInfo(name = "server_revision") val serverRevision: Long? = null,
)
