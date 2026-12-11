package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.model.Money
import kotlin.math.roundToInt

/** Um valor do período e o mesmo valor no período anterior (spec 014, US3); [anterior] nulo em "Todo o período". */
data class Variacao(
    val atual: Money,
    val anterior: Money?,
) {
    /** Quanto subiu (positivo) ou caiu (negativo), em %; sem porcentagem quando o anterior é nulo ou zero. */
    val percentual: Int?
        get() {
            val base = anterior?.takeIf { !it.isZero } ?: return null
            return ((atual - base).cents * CEM / base.abs().cents.toDouble()).roundToInt()
        }

    private companion object {
        const val CEM = 100.0
    }
}
