package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money

/** Despesas do período por forma de transação (spec 006); a chave nula junta as sem forma, dos lançamentos antigos. */
object DespesasPorForma {
    /** Total das saídas no [periodo], por forma. */
    fun calcular(
        lancamentos: List<Lancamento>,
        periodo: Periodo,
    ): Map<FormaTransacao?, Money> =
        lancamentos
            .filter { !it.ehTransferencia && it.saida.isPositive && periodo.contem(it.data) }
            .groupBy { it.forma }
            .mapValues { (_, l) -> Money.sum(l.map { it.saida }) }
}
