package br.app.contacerta.data.db.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.RawQuery
import androidx.sqlite.db.SupportSQLiteQuery
import br.app.contacerta.data.db.entity.LancamentoEntity
import kotlinx.coroutines.flow.Flow

/** Consultas da lista filtrada (regra F1). As consultas são montadas por [ConsultaSql]. */
@Dao
interface LancamentoFiltroDao {
    /** Página de lançamentos para o Paging 3, atualizada quando a tabela muda. */
    @RawQuery(observedEntities = [LancamentoEntity::class])
    fun paginar(consulta: SupportSQLiteQuery): PagingSource<Int, LancamentoEntity>

    /** Totais do rodapé (quantidade, entradas e saídas sem transferências). */
    @RawQuery(observedEntities = [LancamentoEntity::class])
    fun observarTotais(consulta: SupportSQLiteQuery): Flow<TotaisLinha>

    /** Lista curta, atualizada quando a tabela muda (últimas transações do Início). */
    @RawQuery(observedEntities = [LancamentoEntity::class])
    fun observarLista(consulta: SupportSQLiteQuery): Flow<List<LancamentoEntity>>

    /** Lista completa (usada em testes e na exportação da lista filtrada). */
    @RawQuery
    suspend fun listar(consulta: SupportSQLiteQuery): List<LancamentoEntity>
}
