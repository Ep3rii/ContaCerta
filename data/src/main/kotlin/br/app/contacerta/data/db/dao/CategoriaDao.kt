package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import br.app.contacerta.data.db.entity.CategoriaEntity
import kotlinx.coroutines.flow.Flow

/** Acesso à tabela `categorias`. Exclusão é lógica (`deleted_at`); nomes são comparados pela forma normalizada (`nome_norm`). */
@Dao
interface CategoriaDao {
    /** Observa as categorias não excluídas, ordenadas por `ordem` e depois por nome. */
    @Query("SELECT * FROM categorias WHERE deleted_at IS NULL ORDER BY ordem, nome")
    fun observarAtivas(): Flow<List<CategoriaEntity>>

    /** Inclui arquivadas e excluídas, para exibir nomes em históricos. */
    @Query("SELECT * FROM categorias")
    fun observarTodas(): Flow<List<CategoriaEntity>>

    /** Busca a categoria pelo [id], inclusive se estiver excluída; `null` se não existir. */
    @Query("SELECT * FROM categorias WHERE id = :id")
    suspend fun obter(id: String): CategoriaEntity?

    /** Busca a categoria ativa cujo nome normalizado é [nomeNorm] (usado para checar duplicidade); `null` se não houver. */
    @Query("SELECT * FROM categorias WHERE nome_norm = :nomeNorm AND deleted_at IS NULL LIMIT 1")
    suspend fun obterPorNome(nomeNorm: String): CategoriaEntity?

    /** Insere a [categoria] ou substitui a existente com o mesmo id. */
    @Upsert
    suspend fun upsert(categoria: CategoriaEntity)
}
