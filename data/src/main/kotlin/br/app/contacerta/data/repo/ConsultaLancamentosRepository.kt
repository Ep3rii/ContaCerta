package br.app.contacerta.data.repo

import androidx.paging.PagingData
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.filter.TotaisFiltro
import br.app.contacerta.domain.model.Lancamento
import kotlinx.coroutines.flow.Flow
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
