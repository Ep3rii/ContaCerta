package br.app.contacerta.testutil

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.repo.RelatorioRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Relatório em memória, a partir dos lançamentos do [LancamentoRepositoryFake]. */
class RelatorioRepositoryFake(
    private val lancamentos: LancamentoRepositoryFake,
) : RelatorioRepository {
    override fun observarDoPeriodo(periodo: Periodo): Flow<List<Lancamento>> =
        lancamentos.ativos.map { m -> m.values.filter { periodo.contem(it.data) }.sortedBy { it.data } }

    override fun observarDepoisDe(data: LocalDate): Flow<List<Lancamento>> =
        lancamentos.ativos.map { m -> m.values.filter { it.data > data }.sortedBy { it.data } }

    override fun observarRepetindo(): Flow<List<Lancamento>> = lancamentos.ativos.map { m -> m.values.filter { it.repetirDia != null } }
}
