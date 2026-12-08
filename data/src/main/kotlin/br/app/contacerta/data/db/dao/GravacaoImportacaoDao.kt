package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity

/** Gravação em lote da importação, "substituir tudo" e o desfazer (FR-023a). */
@Dao
interface GravacaoImportacaoDao {
    /** Exclusão lógica de todos os lançamentos ativos ("Substituir tudo"). */
    @Query("UPDATE lancamentos SET deleted_at = :agora, updated_at = :agora, device_id = :aparelho, dirty = 1 WHERE deleted_at IS NULL")
    suspend fun excluirTodosLancamentos(
        agora: Long,
        aparelho: String,
    ): Int

    /** Exclusão lógica dos lançamentos criados pela importação (inclusive os editados depois — US4-9). */
    @Query(
        "UPDATE lancamentos SET deleted_at = :agora, updated_at = :agora, device_id = :aparelho, dirty = 1 " +
            "WHERE importacao_id = :importacaoId AND deleted_at IS NULL",
    )
    suspend fun excluirLancamentosDaImportacao(
        importacaoId: String,
        agora: Long,
        aparelho: String,
    ): Int

    /** Grava lançamentos em lote. */
    @Upsert
    suspend fun inserirLancamentos(lancamentos: List<LancamentoEntity>)

    /** Grava contas em lote. */
    @Upsert
    suspend fun inserirContas(contas: List<ContaEntity>)

    /** Grava grupos em lote. */
    @Upsert
    suspend fun inserirGrupos(grupos: List<GrupoEntity>)

    /** Grava categorias em lote. */
    @Upsert
    suspend fun inserirCategorias(categorias: List<CategoriaEntity>)

    /** Grava subcategorias em lote. */
    @Upsert
    suspend fun inserirSubcategorias(subcategorias: List<SubcategoriaEntity>)

    /** Exclusão lógica das contas [ids] que nenhum lançamento ativo usa (como conta ou conta vinculada). */
    @Query(
        "UPDATE contas SET deleted_at = :agora, updated_at = :agora, device_id = :aparelho, dirty = 1 " +
            "WHERE id IN (:ids) AND deleted_at IS NULL AND NOT EXISTS (SELECT 1 FROM lancamentos l " +
            "WHERE l.deleted_at IS NULL AND (l.conta_id = contas.id OR l.conta_vinculada_id = contas.id))",
    )
    suspend fun excluirContasSemUso(
        ids: List<String>,
        agora: Long,
        aparelho: String,
    ): Int

    /** Exclusão lógica das subcategorias [ids] sem lançamentos ativos. */
    @Query(
        "UPDATE subcategorias SET deleted_at = :agora, updated_at = :agora, device_id = :aparelho, dirty = 1 " +
            "WHERE id IN (:ids) AND deleted_at IS NULL AND NOT EXISTS (SELECT 1 FROM lancamentos l " +
            "WHERE l.deleted_at IS NULL AND l.subcategoria_id = subcategorias.id)",
    )
    suspend fun excluirSubcategoriasSemUso(
        ids: List<String>,
        agora: Long,
        aparelho: String,
    ): Int

    /** Exclusão lógica das categorias [ids] sem lançamentos nem subcategorias ativos. */
    @Query(
        "UPDATE categorias SET deleted_at = :agora, updated_at = :agora, device_id = :aparelho, dirty = 1 " +
            "WHERE id IN (:ids) AND deleted_at IS NULL " +
            "AND NOT EXISTS (SELECT 1 FROM lancamentos l WHERE l.deleted_at IS NULL AND l.categoria_id = categorias.id) " +
            "AND NOT EXISTS (SELECT 1 FROM subcategorias s WHERE s.deleted_at IS NULL AND s.categoria_id = categorias.id)",
    )
    suspend fun excluirCategoriasSemUso(
        ids: List<String>,
        agora: Long,
        aparelho: String,
    ): Int

    /** Exclusão lógica dos grupos [ids] sem lançamentos e que não são grupo padrão de categoria ativa. */
    @Query(
        "UPDATE grupos SET deleted_at = :agora, updated_at = :agora, device_id = :aparelho, dirty = 1 " +
            "WHERE id IN (:ids) AND deleted_at IS NULL " +
            "AND NOT EXISTS (SELECT 1 FROM lancamentos l WHERE l.deleted_at IS NULL AND l.grupo_id = grupos.id) " +
            "AND NOT EXISTS (SELECT 1 FROM categorias c WHERE c.deleted_at IS NULL AND c.grupo_padrao_id = grupos.id)",
    )
    suspend fun excluirGruposSemUso(
        ids: List<String>,
        agora: Long,
        aparelho: String,
    ): Int
}
