package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.Money

/** Os blocos novos da aba Relatórios e do relatório exportado (spec 014, US3 e US4). */
data class RelatorioDoPeriodo(
    val receitas: Variacao,
    val despesas: Variacao,
    val saldo: Variacao,
    val receitasPorCategoria: List<TotalCategoria>,
    val despesasPorConta: List<TotalCategoria>,
    val maioresGastos: List<MaiorGasto>,
    val mediaPorDia: Money,
    val mediaPorGasto: Money,
    val compromissos: List<CompromissoDoMes>,
) {
    companion object {
        val VAZIO =
            RelatorioDoPeriodo(
                Variacao(Money.ZERO, null),
                Variacao(Money.ZERO, null),
                Variacao(Money.ZERO, null),
                emptyList(),
                emptyList(),
                emptyList(),
                Money.ZERO,
                Money.ZERO,
                emptyList(),
            )
    }
}
