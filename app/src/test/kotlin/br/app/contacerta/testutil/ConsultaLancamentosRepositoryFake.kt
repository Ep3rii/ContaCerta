package br.app.contacerta.testutil

import androidx.paging.PagingData
import br.app.contacerta.data.repo.ConsultaLancamentosRepository
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.filter.TotaisFiltro
import br.app.contacerta.domain.model.Lancamento
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Consulta da US3 em memória, com as regras de [FiltroLancamentos] (o SQL real é comparado a elas no :data). */
class ConsultaLancamentosRepositoryFake(
    private val lancamentos: LancamentoRepositoryFake,
) : ConsultaLancamentosRepository {
    var falhar = false

    private fun todos(): Flow<List<Lancamento>> =
        lancamentos.observarTodos().map {
            check(!falhar) { "falha simulada" }
            it
        }

    override fun paginar(
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
    ): Flow<PagingData<Lancamento>> = todos().map { PagingData.from(FiltroLancamentos.aplicar(it, filtro, periodo, ordenacao)) }

    override fun observarTotais(
        filtro: FiltroLancamentos,
        periodo: Periodo,
    ): Flow<TotaisFiltro> = todos().map { FiltroLancamentos.totais(FiltroLancamentos.aplicar(it, filtro, periodo, Ordenacao.PADRAO)) }

    override fun observarRecentes(
        ate: kotlinx.datetime.LocalDate,
        limite: Int,
    ): Flow<List<Lancamento>> =
        todos().map { FiltroLancamentos.aplicar(it, FiltroLancamentos(dataFinal = ate), Periodo.TODOS, Ordenacao.PADRAO).take(limite) }

    override suspend fun listar(
        filtro: FiltroLancamentos,
        periodo: Periodo,
        ordenacao: Ordenacao,
    ): List<Lancamento> = FiltroLancamentos.aplicar(lancamentos.observarTodos().first(), filtro, periodo, ordenacao)
}
