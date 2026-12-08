package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Money

/** Indicadores do período (FR-007). */
data class Resumo(
    val receitas: Money,
    val despesas: Money,
    val resultado: Money,
    val transferido: Money,
    val quantidade: Int,
) {
    companion object {
        /** Resumo sem lançamentos: todos os valores zerados e quantidade 0. */
        val VAZIO = Resumo(Money.ZERO, Money.ZERO, Money.ZERO, Money.ZERO, 0)
    }
}
