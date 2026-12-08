package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import br.app.contacerta.data.db.entity.GrupoEntity
import kotlinx.coroutines.flow.Flow

/** Acesso à tabela `grupos`. Exclusão é lógica (`deleted_at`); nomes são comparados pela forma normalizada (`nome_norm`). */
@Dao
interface GrupoDao {
    /** Observa os grupos não excluídos, ordenados por `ordem` e depois por nome. */
    @Query("SELECT * FROM grupos WHERE deleted_at IS NULL ORDER BY ordem, nome")
    fun observarAtivos(): Flow<List<GrupoEntity>>

    /** Busca o grupo pelo [id], inclusive se estiver excluído; `null` se não existir. */
    @Query("SELECT * FROM grupos WHERE id = :id")
    suspend fun obter(id: String): GrupoEntity?

    /** Busca o grupo ativo cujo nome normalizado é [nomeNorm] (usado para checar duplicidade); `null` se não houver. */
    @Query("SELECT * FROM grupos WHERE nome_norm = :nomeNorm AND deleted_at IS NULL LIMIT 1")
    suspend fun obterPorNome(nomeNorm: String): GrupoEntity?

    /** Insere o [grupo] ou substitui o existente com o mesmo id. */
    @Upsert
    suspend fun upsert(grupo: GrupoEntity)
}
