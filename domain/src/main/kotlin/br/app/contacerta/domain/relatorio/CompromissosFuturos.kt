package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.lancamento.GerarRepeticoes
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import kotlinx.datetime.plus

/**
 * Compromissos dos próximos [MESES] meses (spec 014, FR-005): lançamentos já criados com data futura (parcelas) e as
 * próximas ocorrências das repetições ativas, respeitando o prazo delas. Transferências ficam de fora.
 */
object CompromissosFuturos {
    const val MESES = 6

    /** Um item por mês, do mês seguinte a [hoje] até [MESES] meses depois, mesmo os sem nada a pagar ou receber. */
    fun calcular(
        hoje: LocalDate,
        futuros: List<Lancamento>,
        repetindo: List<Lancamento>,
    ): List<CompromissoDoMes> {
        val primeiro = YearMonth(hoje.year, hoje.month).plus(1, DateTimeUnit.MONTH)
        val meses = (0 until MESES).map { primeiro.plus(it, DateTimeUnit.MONTH) }
        val limite = meses.last().let { LocalDate(it.year, it.month, it.numberOfDays) }
        val ocorrencias = futuros.filter { it.data in hoje..limite } + repetindo.flatMap { projetar(it, hoje, limite) }
        val porMes = ocorrencias.filter { !it.ehTransferencia }.groupBy { YearMonth(it.data.year, it.data.month) }
        return meses.map { m ->
            val doMes = porMes[m].orEmpty()
            CompromissoDoMes(Periodo(m.month.number, m.year), Money.sum(doMes.map { it.saida }), Money.sum(doMes.map { it.entrada }))
        }
    }

    /** Próximas cópias da repetição depois de [hoje] e até [limite], sem passar do prazo dela. */
    private fun projetar(
        l: Lancamento,
        hoje: LocalDate,
        limite: LocalDate,
    ): List<Lancamento> {
        val fim = minOf(limite, l.repetirAte ?: limite)
        return generateSequence(l) { atual -> atual.copy(data = GerarRepeticoes.proximaData(atual)) }
            .drop(1)
            .takeWhile { it.data <= fim }
            .filter { it.data > hoje }
            .toList()
    }
}
