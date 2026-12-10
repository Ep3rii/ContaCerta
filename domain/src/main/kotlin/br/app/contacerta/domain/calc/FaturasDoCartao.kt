package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Faturas do cartão de crédito (spec 006, US3), calculadas a partir dos lançamentos, sem nada gravado:
 * - uma compra entra na fatura do próximo fechamento; no próprio dia do fechamento, já vai para a seguinte;
 * - o vencimento é o próximo dia de vencimento depois do fechamento;
 * - o valor é a soma das saídas menos as entradas (estornos) no cartão;
 * - pagamentos são transferências para o cartão e quitam primeiro as faturas mais antigas.
 */
object FaturasDoCartao {
    /** Faturas do [cartao], da mais nova para a mais antiga; vazio se ele não tem dia de fechamento. */
    fun calcular(
        cartao: Conta,
        lancamentos: List<Lancamento>,
        hoje: LocalDate,
    ): List<Fatura> {
        val diaFechamento = cartao.diaFechamento ?: return emptyList()
        val diaVencimento = cartao.diaVencimento ?: diaFechamento
        val doCartao = lancamentos.filter { it.contaId == cartao.id }
        val compras = doCartao.filter { !it.ehTransferencia && (it.saida.isPositive || it.entrada.isPositive) }
        var pagamentos = Money.sum(doCartao.filter { it.ehTransferencia }.map { it.transfEntrada + it.entrada - it.transfSaida - it.saida })
        val porFechamento = compras.groupBy { fechamento(it.data, diaFechamento) }
        val fechamentos = (porFechamento.keys + fechamento(hoje, diaFechamento)).sorted()
        return fechamentos.map { f ->
            val daFatura = porFechamento[f].orEmpty().sortedBy { it.data }
            val total = Money.sum(daFatura.map { it.saida - it.entrada })
            val pago = Money(minOf(pagamentos.cents, total.cents).coerceAtLeast(0))
            pagamentos -= pago
            Fatura(f, vencimento(f, diaVencimento), daFatura, total, pago, situacao(f, total, pago, hoje))
        }.reversed()
    }

    /** Ordem da tela: primeiro as fechadas a pagar (a mais antiga antes), depois a aberta, as futuras e as pagas. */
    fun emOrdemDeAtencao(faturas: List<Fatura>): List<Fatura> =
        faturas.sortedWith(
            compareBy<Fatura> { ORDEM.indexOf(it.situacao) }
                // Fechadas e futuras da mais próxima para a mais distante; pagas da mais recente para a mais antiga.
                .thenBy { if (it.situacao == SituacaoFatura.PAGA) -it.fechamento.toEpochDays() else it.fechamento.toEpochDays() },
        )

    private val ORDEM = listOf(SituacaoFatura.FECHADA, SituacaoFatura.ABERTA, SituacaoFatura.FUTURA, SituacaoFatura.PAGA)

    /** Data em que fecha a fatura que recebe uma compra em [data]. */
    fun fechamento(
        data: LocalDate,
        dia: Int,
    ): LocalDate {
        val noMes = noDia(YearMonth(data.year, data.month), dia)
        return if (data < noMes) noMes else noDia(YearMonth(data.year, data.month).plus(1, kotlinx.datetime.DateTimeUnit.MONTH), dia)
    }

    private fun vencimento(
        fechamento: LocalDate,
        dia: Int,
    ): LocalDate {
        val mes = YearMonth(fechamento.year, fechamento.month)
        val noMes = noDia(mes, dia)
        return if (noMes > fechamento) noMes else noDia(mes.plus(1, kotlinx.datetime.DateTimeUnit.MONTH), dia)
    }

    private fun situacao(
        fechamento: LocalDate,
        total: Money,
        pago: Money,
        hoje: LocalDate,
    ): SituacaoFatura {
        val abertura = fechamento.minus(DatePeriod(months = 1))
        return when {
            total.isPositive && pago >= total -> SituacaoFatura.PAGA
            hoje >= fechamento -> if (total.isPositive) SituacaoFatura.FECHADA else SituacaoFatura.PAGA
            hoje < abertura -> SituacaoFatura.FUTURA
            else -> SituacaoFatura.ABERTA
        }
    }

    /** O [dia] no [mes]; num mês mais curto, o último dia. */
    private fun noDia(
        mes: YearMonth,
        dia: Int,
    ): LocalDate = mes.firstDay.plus(DatePeriod(days = minOf(dia, mes.lastDay.day) - 1))
}
