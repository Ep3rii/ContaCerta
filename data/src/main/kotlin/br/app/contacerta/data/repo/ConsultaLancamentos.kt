package br.app.contacerta.data.repo

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.dao.ConsultaSql
import br.app.contacerta.data.db.paraDominio
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.filter.TotaisFiltro
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Lista filtrada, paginada, e os totais do rodapé (US3). */
interface ConsultaLancamentosRepository {
    /** Lançamentos que atendem ao filtro, em páginas (rolagem contínua com 10.000+ itens — US3-6). */
    fun paginar(
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
    ): Flow<PagingData<Lancamento>>

    /** Totais do rodapé para o mesmo filtro (FR-012). */
    fun observarTotais(
        filtro: FiltroLancamentos,
        periodo: Periodo,
    ): Flow<TotaisFiltro>

    /** As [limite] transações mais recentes até [ate], inclusive; uma transferência em par conta uma vez. */
    fun observarRecentes(
        ate: LocalDate,
        limite: Int,
    ): Flow<List<Lancamento>>

    /** Lista completa filtrada e ordenada (exportação da lista filtrada — FR-024). */
    suspend fun listar(
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
    ): List<Lancamento>
}

/** Implementação em SQL (research R11), com as mesmas regras de `FiltroLancamentos`. */
class ConsultaLancamentosRepositoryImpl(
    private val db: ContaCertaDatabase,
) : ConsultaLancamentosRepository {
    private val dao get() = db.lancamentoFiltroDao()

    override fun paginar(
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
    ): Flow<PagingData<Lancamento>> =
        Pager(PagingConfig(pageSize = TAMANHO_PAGINA, enablePlaceholders = false)) {
            dao.paginar(ConsultaSql.lista(filtro, periodo, ordenacao))
        }.flow.map { pagina -> pagina.map { it.paraDominio() } }

    override fun observarTotais(
        filtro: FiltroLancamentos,
        periodo: Periodo,
    ): Flow<TotaisFiltro> =
        dao.observarTotais(ConsultaSql.totais(filtro, periodo)).map { TotaisFiltro(it.quantidade, Money(it.entradas), Money(it.saidas)) }

    override fun observarRecentes(
        ate: LocalDate,
        limite: Int,
    ): Flow<List<Lancamento>> =
        dao
            .observarLista(ConsultaSql.lista(FiltroLancamentos(dataFinal = ate), Periodo.TODOS, Ordenacao.PADRAO, limite))
            .map { lista -> lista.map { it.paraDominio() } }

    override suspend fun listar(
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
    ): List<Lancamento> = dao.listar(ConsultaSql.lista(filtro, periodo, ordenacao)).map { it.paraDominio() }

    private companion object {
        const val TAMANHO_PAGINA = 60
    }
}
