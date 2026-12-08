package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money

/** Regra R3: despesas por categoria, rosca (7 maiores + "Outras") e ranking (8 maiores). */
object RankingCategorias {
    /** Quantidade de categorias com fatia própria na rosca; as demais somam em "Outras". */
    const val FATIAS_ROSCA = 7

    /** Quantidade de categorias mostradas no ranking. */
    const val TAMANHO_RANKING = 8

    /** Nome da fatia que agrupa as categorias além das [FATIAS_ROSCA] maiores. */
    const val NOME_OUTRAS = "Outras"

    /** Soma das saídas não-transferência por categoria no período, por valor (desc) e nome (asc). */
    fun despesasPorCategoria(
        lancamentos: List<Lancamento>,
        periodo: Periodo,
        categorias: List<Categoria>,
    ): List<TotalCategoria> {
        val nomes = categorias.associate { it.id to it.nome }
        val somas = linkedMapOf<Id, Money>()
        for (l in lancamentos) {
            if (l.ehTransferencia || !l.saida.isPositive || !periodo.contem(l.data)) continue
            somas[l.categoriaId] = (somas[l.categoriaId] ?: Money.ZERO) + l.saida
        }
        return somas
            .map { (id, valor) -> TotalCategoria(id, nomes[id] ?: id, valor) }
            .sortedWith(compareByDescending<TotalCategoria> { it.valor }.thenBy { it.nome })
    }

    /** Soma dos valores de [totais], em centavos (base dos percentuais da rosca e do ranking). */
    fun total(totais: List<TotalCategoria>): Money = Money.sum(totais.map { it.valor })

    /**
     * Fatias da rosca: as [FATIAS_ROSCA] primeiras de [totais] (já ordenados por [despesasPorCategoria]) mais uma
     * fatia "Outras" (`categoriaId` nulo) com a soma do resto, só quando esse resto for positivo.
     */
    fun rosca(totais: List<TotalCategoria>): List<TotalCategoria> {
        val resto = total(totais.drop(FATIAS_ROSCA))
        val top = totais.take(FATIAS_ROSCA)
        return if (resto.isPositive) top + TotalCategoria(null, NOME_OUTRAS, resto) else top
    }

    /** As [TAMANHO_RANKING] maiores categorias de [totais], já ordenados por [despesasPorCategoria]. */
    fun ranking(totais: List<TotalCategoria>): List<TotalCategoria> = totais.take(TAMANHO_RANKING)
}
