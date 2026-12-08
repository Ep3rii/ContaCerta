package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate

/** Regra S1: saldo atual de uma conta (FR-018). */
object SaldoConta {
    /**
     * Saldo inicial + entradas − saídas + recebidas − enviadas de todo o histórico da [conta] até [hoje],
     * inclusive. Lançamentos com data futura ficam de fora.
     */
    fun calcular(
        conta: Conta,
        lancamentos: List<Lancamento>,
        hoje: LocalDate,
    ): Money =
        lancamentos
            .filter { it.contaId == conta.id && it.data <= hoje }
            .fold(conta.saldoInicial) { saldo, l -> saldo + l.entrada - l.saida + l.transfEntrada - l.transfSaida }
}
