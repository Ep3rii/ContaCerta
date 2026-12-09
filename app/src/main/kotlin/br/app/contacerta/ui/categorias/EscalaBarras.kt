package br.app.contacerta.ui.categorias

import br.app.contacerta.domain.calc.ResultadoRegra

private const val FOLGA_META = 1.2f

/** Fração da renda que enche as barras: a mesma nas três, com folga depois da maior meta. */
internal fun escalaBarras(regra: ResultadoRegra): Float {
    val maiorMeta = regra.faixas.maxOf { it.meta } / 100f * FOLGA_META
    val maiorGasto = regra.faixas.maxOf { it.realizado.cents.toFloat() / regra.receitas.cents }
    return maxOf(maiorMeta, maiorGasto)
}
