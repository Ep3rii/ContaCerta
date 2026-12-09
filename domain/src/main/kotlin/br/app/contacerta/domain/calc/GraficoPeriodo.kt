package br.app.contacerta.domain.calc

import kotlinx.datetime.LocalDate

/** Gráfico de receitas e despesas do período, com uma barra por dia, semana, mês ou ano. */
data class GraficoPeriodo(
    val agrupamento: Agrupamento,
    /** Primeiro e último dia cobertos; em "Todo o período", do primeiro ao último lançamento. */
    val intervalo: ClosedRange<LocalDate>,
    val barras: List<BarraGrafico>,
) {
    /** `true` se nenhuma barra tem valor. */
    val semValores: Boolean get() = barras.all { it.receitas.isZero && it.despesas.isZero }
}
