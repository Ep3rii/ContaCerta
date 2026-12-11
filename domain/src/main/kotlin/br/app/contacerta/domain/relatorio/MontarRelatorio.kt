package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * Calcula os blocos novos dos relatórios (spec 014, FR-004). Receita é entrada e despesa é saída, sem transferências,
 * como no resumo do período: os números batem com os que a tela já mostrava.
 */
object MontarRelatorio {
    private const val MAIORES = 5

    /** Relatório do período de [d]. */
    fun montar(d: DadosRelatorio): RelatorioDoPeriodo {
        val atual = d.lancamentos.filter { !it.ehTransferencia }
        val anterior = d.anteriores?.filter { !it.ehTransferencia }
        val receitas = Money.sum(atual.map { it.entrada })
        val despesas = Money.sum(atual.map { it.saida })
        val receitasAntes = anterior?.let { l -> Money.sum(l.map { it.entrada }) }
        val despesasAntes = anterior?.let { l -> Money.sum(l.map { it.saida }) }
        val gastos = atual.filter { it.saida.isPositive }
        return RelatorioDoPeriodo(
            receitas = Variacao(receitas, receitasAntes),
            despesas = Variacao(despesas, despesasAntes),
            saldo = Variacao(receitas - despesas, receitasAntes?.let { r -> despesasAntes?.let { r - it } }),
            receitasPorCategoria = somar(atual.filter { it.entrada.isPositive }, d.nomesCategorias, { it.categoriaId }) { it.entrada },
            despesasPorConta = somar(gastos, d.nomesContas, { it.contaId }) { it.saida },
            maioresGastos =
                gastos.sortedByDescending { it.saida }.take(MAIORES).map {
                    MaiorGasto(
                        it.data,
                        it.descricao,
                        d.nomesCategorias[it.categoriaId].orEmpty(),
                        d.nomesContas[it.contaId].orEmpty(),
                        it.saida,
                    )
                },
            mediaPorDia = Money(despesas.cents / dias(d)),
            mediaPorGasto = if (gastos.isEmpty()) Money.ZERO else Money(despesas.cents / gastos.size),
            compromissos = CompromissosFuturos.calcular(d.hoje, d.futuros, d.repetindo),
        )
    }

    private fun somar(
        lancamentos: List<Lancamento>,
        nomes: Map<Id, String>,
        chave: (Lancamento) -> Id,
        valor: (Lancamento) -> Money,
    ): List<TotalCategoria> =
        lancamentos
            .groupBy(chave)
            .map { (id, l) -> TotalCategoria(id, nomes[id] ?: id, Money.sum(l.map(valor))) }
            .sortedWith(compareByDescending<TotalCategoria> { it.valor }.thenBy { it.nome })

    /** Dias do período até hoje (um mês em andamento conta só os dias que já passaram); "Tudo" vai do 1º ao último lançamento. */
    private fun dias(d: DadosRelatorio): Long {
        val intervalo = d.periodo.intervalo()
        val inicio: LocalDate = intervalo?.start ?: d.lancamentos.minOfOrNull { it.data } ?: return 1
        val fim: LocalDate = minOf(intervalo?.endInclusive ?: d.lancamentos.maxOf { it.data }, maxOf(d.hoje, inicio))
        return (inicio.daysUntil(fim) + 1).toLong().coerceAtLeast(1)
    }
}
