package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.plus
import kotlinx.datetime.yearsUntil

/**
 * Regra R2 da spec 006: receitas × despesas do período, sem transferências. O tamanho das barras depende da duração:
 * até 14 dias, por dia; até 3 meses, por semana; até 2 anos, por mês; acima disso, por ano. Assim a semana sai por dia,
 * o mês por semana e o ano por mês. Em "Todo o período", vale o intervalo entre o primeiro e o último lançamento.
 */
object GraficoDoPeriodo {
    private const val MAXIMO_POR_DIA = 14
    private const val MAXIMO_POR_SEMANA = 92
    private const val MAXIMO_POR_MES = 731
    private const val DIAS_NA_SEMANA = 7

    /** Agrupamento para um intervalo de [inicio] a [fim]. */
    fun agrupamento(
        inicio: LocalDate,
        fim: LocalDate,
    ): Agrupamento {
        val dias = inicio.daysUntil(fim) + 1
        return when {
            dias <= MAXIMO_POR_DIA -> Agrupamento.DIA
            dias <= MAXIMO_POR_SEMANA -> Agrupamento.SEMANA
            dias <= MAXIMO_POR_MES -> Agrupamento.MES
            else -> Agrupamento.ANO
        }
    }

    /** Gráfico a partir dos totais por dia; `null` em "Todo o período" sem nenhum lançamento. */
    fun calcular(
        dias: List<TotalDia>,
        periodo: Periodo,
    ): GraficoPeriodo? {
        val intervalo = periodo.intervalo() ?: dias.takeIf { it.isNotEmpty() }?.let { d -> d.minOf { it.data }..d.maxOf { it.data } }
        intervalo ?: return null
        val agrupamento = agrupamento(intervalo.start, intervalo.endInclusive)
        val faixas = faixas(intervalo, agrupamento)
        val receitas = Array(faixas.size) { Money.ZERO }
        val despesas = Array(faixas.size) { Money.ZERO }
        dias.filter { it.data in intervalo }.forEach {
            val i = indice(intervalo.start, it.data, agrupamento)
            receitas[i] += it.receitas
            despesas[i] += it.despesas
        }
        val barras =
            faixas.mapIndexed { i, f ->
                val rotulo = RotuloBarra.curto(f.start, agrupamento, faixas.size)
                val descricao = RotuloBarra.completo(f.start, f.endInclusive, agrupamento)
                BarraGrafico(f.start, f.endInclusive, receitas[i], despesas[i], rotulo, descricao)
            }
        return GraficoPeriodo(agrupamento, intervalo, barras)
    }

    /** O mesmo gráfico, a partir dos lançamentos (usado nos testes e para conferir o SQL). */
    fun deLancamentos(
        lancamentos: List<Lancamento>,
        periodo: Periodo,
    ): GraficoPeriodo? = calcular(totaisPorDia(lancamentos), periodo)

    /** Receitas e despesas de cada dia com lançamentos, sem transferências. */
    fun totaisPorDia(lancamentos: List<Lancamento>): List<TotalDia> =
        lancamentos
            .filterNot { it.ehTransferencia }
            .groupBy { it.data }
            .map { (data, l) -> TotalDia(data, l.fold(Money.ZERO) { s, x -> s + x.entrada }, l.fold(Money.ZERO) { s, x -> s + x.saida }) }
            .sortedBy { it.data }

    private fun indice(
        inicio: LocalDate,
        data: LocalDate,
        agrupamento: Agrupamento,
    ): Int =
        when (agrupamento) {
            Agrupamento.DIA -> inicio.daysUntil(data)
            Agrupamento.SEMANA -> inicio.daysUntil(data) / DIAS_NA_SEMANA
            Agrupamento.MES -> primeiroDoMes(inicio).monthsUntil(data)
            Agrupamento.ANO -> LocalDate(inicio.year, 1, 1).yearsUntil(data)
        }

    private fun faixas(
        intervalo: ClosedRange<LocalDate>,
        agrupamento: Agrupamento,
    ): List<ClosedRange<LocalDate>> {
        val passo =
            when (agrupamento) {
                Agrupamento.DIA -> DatePeriod(days = 1)
                Agrupamento.SEMANA -> DatePeriod(days = DIAS_NA_SEMANA)
                Agrupamento.MES -> DatePeriod(months = 1)
                Agrupamento.ANO -> DatePeriod(years = 1)
            }
        var base =
            when (agrupamento) {
                Agrupamento.MES -> primeiroDoMes(intervalo.start)
                Agrupamento.ANO -> LocalDate(intervalo.start.year, 1, 1)
                else -> intervalo.start
            }
        val faixas = mutableListOf<ClosedRange<LocalDate>>()
        while (base <= intervalo.endInclusive) {
            val proxima = base.plus(passo)
            faixas += maxOf(base, intervalo.start)..minOf(proxima.minus(DatePeriod(days = 1)), intervalo.endInclusive)
            base = proxima
        }
        return faixas
    }

    private fun primeiroDoMes(data: LocalDate): LocalDate = LocalDate(data.year, data.month, 1)
}
