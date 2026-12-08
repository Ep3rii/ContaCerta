package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import kotlinx.coroutines.flow.Flow

/** Acesso à tabela `subcategorias`. O nome é único dentro da categoria-mãe, comparado pela forma normalizada (`nome_norm`). */
@Dao
interface SubcategoriaDao {
    /** Observa as subcategorias não excluídas, ordenadas por nome. */
    @Query("SELECT * FROM subcategorias WHERE deleted_at IS NULL ORDER BY nome")
    fun observarAtivas(): Flow<List<SubcategoriaEntity>>

    /** Busca a subcategoria pelo [id], inclusive se estiver excluída; `null` se não existir. */
    @Query("SELECT * FROM subcategorias WHERE id = :id")
    suspend fun obter(id: String): SubcategoriaEntity?

    /** Busca a subcategoria ativa da categoria [categoriaId] cujo nome normalizado é [nomeNorm]; `null` se não houver. */
    @Query(
        "SELECT * FROM subcategorias WHERE categoria_id = :categoriaId AND nome_norm = :nomeNorm " +
            "AND deleted_at IS NULL LIMIT 1",
    )
    suspend fun obterPorNome(
        categoriaId: String,
        nomeNorm: String,
    ): SubcategoriaEntity?

    /** Insere a [subcategoria] ou substitui a existente com o mesmo id. */
    @Upsert
    suspend fun upsert(subcategoria: SubcategoriaEntity)
}
