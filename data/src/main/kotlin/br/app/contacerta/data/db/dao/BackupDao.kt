package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ConfigUsuarioEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity

/** Leitura e gravação de tabelas inteiras (com tombstones) para o backup completo (contracts/backup-format.md). */
@Suppress("TooManyFunctions")
@Dao
interface BackupDao {
    /** Todos os grupos, inclusive excluídos. */
    @Query("SELECT * FROM grupos")
    suspend fun grupos(): List<GrupoEntity>

    /** Todas as contas, inclusive excluídas. */
    @Query("SELECT * FROM contas")
    suspend fun contas(): List<ContaEntity>

    /** Todas as categorias, inclusive excluídas. */
    @Query("SELECT * FROM categorias")
    suspend fun categorias(): List<CategoriaEntity>

    /** Todas as subcategorias, inclusive excluídas. */
    @Query("SELECT * FROM subcategorias")
    suspend fun subcategorias(): List<SubcategoriaEntity>

    /** Todos os lançamentos, inclusive excluídos. */
    @Query("SELECT * FROM lancamentos")
    suspend fun lancamentos(): List<LancamentoEntity>

    /** Metas 50/30/20. */
    @Query("SELECT * FROM config_usuario WHERE id = 1")
    suspend fun config(): ConfigUsuarioEntity?

    /** `true` se houver algum lançamento ou cadastro ativo. */
    @Query(
        "SELECT EXISTS(SELECT 1 FROM lancamentos WHERE deleted_at IS NULL) OR EXISTS(SELECT 1 FROM contas WHERE deleted_at IS NULL) " +
            "OR EXISTS(SELECT 1 FROM categorias WHERE deleted_at IS NULL) OR EXISTS(SELECT 1 FROM grupos WHERE deleted_at IS NULL)",
    )
    suspend fun temDados(): Boolean

    /** Grava grupos. */
    @Upsert
    suspend fun gravarGrupos(itens: List<GrupoEntity>)

    /** Grava contas. */
    @Upsert
    suspend fun gravarContas(itens: List<ContaEntity>)

    /** Grava categorias. */
    @Upsert
    suspend fun gravarCategorias(itens: List<CategoriaEntity>)

    /** Grava subcategorias. */
    @Upsert
    suspend fun gravarSubcategorias(itens: List<SubcategoriaEntity>)

    /** Grava lançamentos. */
    @Upsert
    suspend fun gravarLancamentos(itens: List<LancamentoEntity>)

    /** Grava as metas. */
    @Upsert
    suspend fun gravarConfig(config: ConfigUsuarioEntity)
}
