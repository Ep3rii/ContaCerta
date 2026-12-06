package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import br.app.contacerta.data.db.entity.SyncCursorEntity
import br.app.contacerta.data.db.entity.SyncLogEntity
import kotlinx.coroutines.flow.Flow

/** Cursores, log e marcações da sincronização (contracts/sync-protocol.md). */
@Dao
interface SyncDao {
    /** Cursor da [tabela] (0 se nunca sincronizou). */
    @Query("SELECT COALESCE((SELECT ultima_revision FROM sync_cursor WHERE tabela = :tabela), 0)")
    suspend fun cursor(tabela: String): Long

    /** Grava o cursor. */
    @Upsert
    suspend fun gravarCursor(cursor: SyncCursorEntity)

    /** Apaga todos os cursores (sair da conta ou primeiro login). */
    @Query("DELETE FROM sync_cursor")
    suspend fun limparCursores()

    /** Registra um ciclo. */
    @Insert
    suspend fun inserirLog(log: SyncLogEntity)

    /** Mantém só as [limite] linhas mais recentes do log. */
    @Query("DELETE FROM sync_log WHERE id NOT IN (SELECT id FROM sync_log ORDER BY id DESC LIMIT :limite)")
    suspend fun aparar(limite: Int)

    /** Registra um ciclo e apara o log a 50 linhas. */
    @Transaction
    suspend fun registrar(log: SyncLogEntity) {
        inserirLog(log)
        aparar(LIMITE_LOG)
    }

    /** Últimos registros do log, do mais recente para o mais antigo. */
    @Query("SELECT * FROM sync_log ORDER BY id DESC LIMIT :limite")
    fun observarLog(limite: Int = LIMITE_LOG): Flow<List<SyncLogEntity>>

    /** Quantidade de registros pendentes de envio, em todas as tabelas sincronizáveis. */
    @Query(
        "SELECT (SELECT COUNT(*) FROM grupos WHERE dirty = 1) + (SELECT COUNT(*) FROM contas WHERE dirty = 1) + " +
            "(SELECT COUNT(*) FROM categorias WHERE dirty = 1) + (SELECT COUNT(*) FROM subcategorias WHERE dirty = 1) + " +
            "(SELECT COUNT(*) FROM lancamentos WHERE dirty = 1) + (SELECT COUNT(*) FROM config_usuario WHERE dirty = 1)",
    )
    fun observarPendentes(): Flow<Int>

    /** Primeiro login: tudo o que existe localmente passa a ser enviado (US7-1). */
    @Query("UPDATE grupos SET dirty = 1")
    suspend fun marcarGrupos()

    /** Marca todos os registros da tabela para envio. */
    @Query("UPDATE contas SET dirty = 1")
    suspend fun marcarContas()

    /** Marca todos os registros da tabela para envio. */
    @Query("UPDATE categorias SET dirty = 1")
    suspend fun marcarCategorias()

    /** Marca todos os registros da tabela para envio. */
    @Query("UPDATE subcategorias SET dirty = 1")
    suspend fun marcarSubcategorias()

    /** Marca todos os registros da tabela para envio. */
    @Query("UPDATE lancamentos SET dirty = 1")
    suspend fun marcarLancamentos()

    /** Marca todos os registros da tabela para envio. */
    @Query("UPDATE config_usuario SET dirty = 1")
    suspend fun marcarConfig()

    /** Marca todos os registros para envio e zera os cursores, numa transação. */
    @Transaction
    suspend fun marcarTudoParaEnvio() {
        marcarGrupos()
        marcarContas()
        marcarCategorias()
        marcarSubcategorias()
        marcarLancamentos()
        marcarConfig()
        limparCursores()
    }

    companion object {
        /** Retenção do log (data-model.md). */
        const val LIMITE_LOG = 50
    }
}
