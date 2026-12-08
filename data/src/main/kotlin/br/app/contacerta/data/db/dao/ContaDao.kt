package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import br.app.contacerta.data.db.entity.ContaEntity
import kotlinx.coroutines.flow.Flow

/** Acesso à tabela `contas`. Exclusão é lógica (`deleted_at`); nomes são comparados pela forma normalizada (`nome_norm`). */
@Dao
interface ContaDao {
    /** Observa as contas não excluídas, ordenadas por `ordem` e depois por nome. */
    @Query("SELECT * FROM contas WHERE deleted_at IS NULL ORDER BY ordem, nome")
    fun observarAtivas(): Flow<List<ContaEntity>>

    /** Busca a conta pelo [id], inclusive se estiver excluída; `null` se não existir. */
    @Query("SELECT * FROM contas WHERE id = :id")
    suspend fun obter(id: String): ContaEntity?

    /** Busca a conta ativa cujo nome normalizado é [nomeNorm] (usado para checar duplicidade); `null` se não houver. */
    @Query("SELECT * FROM contas WHERE nome_norm = :nomeNorm AND deleted_at IS NULL LIMIT 1")
    suspend fun obterPorNome(nomeNorm: String): ContaEntity?

    /** Insere a [conta] ou substitui a existente com o mesmo id. */
    @Upsert
    suspend fun upsert(conta: ContaEntity)
}
