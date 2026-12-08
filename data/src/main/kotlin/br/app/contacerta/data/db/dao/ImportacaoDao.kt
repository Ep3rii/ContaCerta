package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.ImportacaoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import kotlinx.coroutines.flow.Flow

/** Registro das importações (US4) e o estado atual usado para montar o plano. */
@Dao
interface ImportacaoDao {
    /** Importação mais recente (de qualquer modo). */
    @Query("SELECT * FROM importacoes ORDER BY iniciada_em DESC LIMIT 1")
    fun observarUltima(): Flow<ImportacaoEntity?>

    /** Importação mais recente (de qualquer modo). */
    @Query("SELECT * FROM importacoes ORDER BY iniciada_em DESC LIMIT 1")
    suspend fun ultima(): ImportacaoEntity?

    /** Grava (cria ou atualiza) o registro da importação. */
    @Upsert
    suspend fun upsert(importacao: ImportacaoEntity)

    /** Chaves de duplicidade (regra I3) dos lançamentos ativos. */
    @Query("SELECT dedupe_key FROM lancamentos WHERE deleted_at IS NULL")
    suspend fun chavesAtivas(): List<String>

    /** `true` se existe algum lançamento ativo. */
    @Query("SELECT EXISTS(SELECT 1 FROM lancamentos WHERE deleted_at IS NULL)")
    suspend fun temLancamentos(): Boolean

    /** Contas não excluídas (inclusive arquivadas), para reaproveitar pelo nome. */
    @Query("SELECT * FROM contas WHERE deleted_at IS NULL")
    suspend fun contas(): List<ContaEntity>

    /** Grupos não excluídos (inclusive arquivados). */
    @Query("SELECT * FROM grupos WHERE deleted_at IS NULL")
    suspend fun grupos(): List<GrupoEntity>

    /** Categorias não excluídas (inclusive arquivadas). */
    @Query("SELECT * FROM categorias WHERE deleted_at IS NULL")
    suspend fun categorias(): List<CategoriaEntity>

    /** Subcategorias não excluídas (inclusive arquivadas). */
    @Query("SELECT * FROM subcategorias WHERE deleted_at IS NULL")
    suspend fun subcategorias(): List<SubcategoriaEntity>
}
