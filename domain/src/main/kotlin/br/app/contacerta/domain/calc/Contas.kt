package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate

/**
 * Movimento de uma conta no período (regra C1, FR-018). Entradas e saídas não incluem transferências;
 * recebidas e enviadas seguem a regra T2 (valores de transferência + Entrada/Saída de lançamentos de transferência).
 */
data class ResumoConta(
    val contaId: Id,
    val entradas: Money = Money.ZERO,
    val saidas: Money = Money.ZERO,
    val recebidas: Money = Money.ZERO,
    val enviadas: Money = Money.ZERO,
    val quantidade: Int = 0,
) {
    /** Resultado do período: entradas − saídas (transferências ficam fora). */
    val resultado: Money get() = entradas - saidas

    /** Soma dois resumos (usado no consolidado de todas as contas). */
    operator fun plus(outro: ResumoConta) =
        copy(
            entradas = entradas + outro.entradas,
            saidas = saidas + outro.saidas,
            recebidas = recebidas + outro.recebidas,
            enviadas = enviadas + outro.enviadas,
            quantidade = quantidade + outro.quantidade,
        )
}

/** Regra C1: movimento de cada conta no período (inclui datas futuras, como os demais totais do período). */
object ResumoPorConta {
    /** Resumo por conta dos [lancamentos] dentro do [periodo]. Contas sem movimento não aparecem no mapa. */
    fun calcular(
        lancamentos: List<Lancamento>,
        periodo: Periodo,
    ): Map<Id, ResumoConta> =
        lancamentos
            .filter { periodo.contem(it.data) }
            .groupBy { it.contaId }
            .mapValues { (conta, ls) -> ls.fold(ResumoConta(conta)) { r, l -> r + doLancamento(l) } }

    /** Consolidado de todas as contas (US5-5). */
    fun consolidar(resumos: Collection<ResumoConta>): ResumoConta = resumos.fold(ResumoConta("")) { a, b -> a + b }

    private fun doLancamento(l: Lancamento): ResumoConta =
        if (l.ehTransferencia) {
            ResumoConta(l.contaId, recebidas = TransferenciaRule.recebido(l), enviadas = TransferenciaRule.enviado(l), quantidade = 1)
        } else {
            ResumoConta(l.contaId, entradas = l.entrada, saidas = l.saida, quantidade = 1)
        }
}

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
