package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import br.app.contacerta.data.db.entity.LancamentoEntity

/** Consultas para excluir cadastros com destino (FR-016) e recalcular lançamentos de uma categoria. */
@Dao
interface ManutencaoCadastrosDao {
    /** Lançamentos ativos da conta, como conta ou como conta vinculada. */
    @Query("SELECT * FROM lancamentos WHERE deleted_at IS NULL AND (conta_id = :id OR conta_vinculada_id = :id)")
    suspend fun lancamentosDaConta(id: String): List<LancamentoEntity>

    /** Lançamentos ativos da categoria. */
    @Query("SELECT * FROM lancamentos WHERE deleted_at IS NULL AND categoria_id = :id")
    suspend fun lancamentosDaCategoria(id: String): List<LancamentoEntity>

    /** Lançamentos ativos da subcategoria. */
    @Query("SELECT * FROM lancamentos WHERE deleted_at IS NULL AND subcategoria_id = :id")
    suspend fun lancamentosDaSubcategoria(id: String): List<LancamentoEntity>

    /** Lançamentos ativos do grupo. */
    @Query("SELECT * FROM lancamentos WHERE deleted_at IS NULL AND grupo_id = :id")
    suspend fun lancamentosDoGrupo(id: String): List<LancamentoEntity>

    /** Troca o grupo padrão das categorias ativas que usavam o grupo [id]. */
    @Query(
        "UPDATE categorias SET grupo_padrao_id = :destino, updated_at = :agora, device_id = :aparelho, dirty = 1 " +
            "WHERE grupo_padrao_id = :id AND deleted_at IS NULL",
    )
    suspend fun trocarGrupoPadrao(
        id: String,
        destino: String?,
        agora: Long,
        aparelho: String,
    )

    /** Exclusão lógica das subcategorias da categoria [categoriaId]. */
    @Query(
        "UPDATE subcategorias SET deleted_at = :agora, updated_at = :agora, device_id = :aparelho, dirty = 1 " +
            "WHERE categoria_id = :categoriaId AND deleted_at IS NULL",
    )
    suspend fun excluirSubcategoriasDa(
        categoriaId: String,
        agora: Long,
        aparelho: String,
    )
}
