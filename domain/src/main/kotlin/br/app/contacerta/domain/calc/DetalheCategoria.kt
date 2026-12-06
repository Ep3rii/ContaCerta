package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.Subcategoria

/** Linha do detalhamento de uma categoria: subcategoria (ou "Sem subcategoria", com id nulo) e valor. */
data class ItemDetalhe(
    val subcategoriaId: Id?,
    val nome: String,
    val valor: Money,
)

/** Detalhamento de uma categoria por subcategoria (FR-021, US6-4): despesas do período, maior primeiro. */
object DetalheCategoria {
    /** Nome da linha dos lançamentos sem subcategoria. */
    const val SEM_SUBCATEGORIA = "Sem subcategoria"

    /** Monta as linhas a partir das despesas por subcategoria (chave nula = sem subcategoria). */
    fun calcular(
        despesasPorSubcategoria: Map<Id?, Money>,
        subcategorias: List<Subcategoria>,
    ): List<ItemDetalhe> {
        val nomes = subcategorias.associate { it.id to it.nome }
        return despesasPorSubcategoria
            .filterValues { it.isPositive }
            .map { (id, valor) -> ItemDetalhe(id, id?.let { nomes[it] ?: it } ?: SEM_SUBCATEGORIA, valor) }
            .sortedWith(compareByDescending<ItemDetalhe> { it.valor }.thenBy { it.nome })
    }

    /** Despesas (saídas não-transferência) da [categoriaId] no período, por subcategoria. */
    fun despesasPorSubcategoria(
        lancamentos: List<Lancamento>,
        periodo: Periodo,
        categoriaId: Id,
    ): Map<Id?, Money> =
        lancamentos
            .filter { it.categoriaId == categoriaId && !it.ehTransferencia && it.saida.isPositive && periodo.contem(it.data) }
            .groupBy { it.subcategoriaId }
            .mapValues { (_, ls) -> Money.sum(ls.map { it.saida }) }

    /** Total das linhas (base dos percentuais). */
    fun total(itens: List<ItemDetalhe>): Money = Money.sum(itens.map { it.valor })
}
