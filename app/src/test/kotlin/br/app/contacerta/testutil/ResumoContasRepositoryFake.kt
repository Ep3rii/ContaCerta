package br.app.contacerta.testutil

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.Id
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Movimento e saldo por conta calculados pelas regras do domínio sobre o [LancamentoRepositoryFake]. */
class ResumoContasRepositoryFake(
    private val lancamentos: LancamentoRepositoryFake,
    private val cadastros: CadastroRepositoryFake,
) : br.app.contacerta.domain.repo.ResumoContasRepository {
    override fun observarResumoPorConta(periodo: Periodo): Flow<Map<Id, br.app.contacerta.domain.calc.ResumoConta>> =
        lancamentos.observarTodos().map { br.app.contacerta.domain.calc.ResumoPorConta.calcular(it, periodo) }

    override fun observarSaldos(hoje: kotlinx.datetime.LocalDate): Flow<Map<Id, br.app.contacerta.domain.model.Money>> =
        combine(lancamentos.observarTodos(), cadastros.contas) { ls, contas ->
            contas.associate { it.id to br.app.contacerta.domain.calc.SaldoConta.calcular(it, ls, hoje) }
        }
}
