package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import br.app.contacerta.data.db.entity.LancamentoEntity

/** Consultas da exportação: nomes dos cadastros e os dois lados das transferências (FR-024). */
@Dao
interface ExportacaoDao {
    /** Nomes de todas as contas, inclusive excluídas, para a exportação. */
    @Query("SELECT id, nome FROM contas")
    suspend fun nomesContas(): List<IdNome>

    /** Nomes de todas as categorias, inclusive excluídas. */
    @Query("SELECT id, nome FROM categorias")
    suspend fun nomesCategorias(): List<IdNome>

    /** Nomes de todas as subcategorias, inclusive excluídas. */
    @Query("SELECT id, nome FROM subcategorias")
    suspend fun nomesSubcategorias(): List<IdNome>

    /** Nomes de todos os grupos, inclusive excluídos. */
    @Query("SELECT id, nome FROM grupos")
    suspend fun nomesGrupos(): List<IdNome>

    /** Lados ativos das transferências [ids] (para exportar as duas linhas — FR-001a). */
    @Query("SELECT * FROM lancamentos WHERE transferencia_id IN (:ids) AND deleted_at IS NULL")
    suspend fun ladosDasTransferencias(ids: List<String>): List<LancamentoEntity>
}
