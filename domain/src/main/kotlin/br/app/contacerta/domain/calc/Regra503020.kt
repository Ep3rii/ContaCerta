package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money

/**
 * Regra M1 (FR-019): base = Receitas do período; realizado por faixa = Σ saída de lançamentos que não são
 * transferência e cujo grupo tem a faixa. As comparações com a meta são feitas em centavos inteiros (sem
 * arredondar percentuais): realizado × 100 ≤ meta × receitas.
 */
object Regra503020 {
    /** Faixas mostradas, na ordem da tela. */
    val FAIXAS = listOf(FaixaRegra.NECESSIDADES, FaixaRegra.DESEJOS, FaixaRegra.FUTURO)

    private const val CEM = 100L

    /** Calcula as faixas a partir das despesas por grupo (como o banco entrega) e da faixa de cada grupo. */
    fun calcular(
        receitas: Money,
        despesasPorGrupo: Map<Id, Money>,
        grupos: List<Grupo>,
        config: ConfigUsuario,
    ): ResultadoRegra {
        if (!receitas.isPositive) return ResultadoRegra(receitas, emptyList())
        val faixaDoGrupo = grupos.associate { it.id to it.faixa }
        val porFaixa = despesasPorGrupo.entries.groupBy({ faixaDoGrupo[it.key] ?: FaixaRegra.NENHUMA }, { it.value })
        val faixas =
            FAIXAS.map { f ->
                val realizado = Money.sum(porFaixa[f].orEmpty())
                val meta = meta(f, config)
                val limite = receitas.cents.toBigInteger() * meta.toBigInteger()
                val gasto = realizado.cents.toBigInteger() * CEM.toBigInteger()
                val dentro = if (f == FaixaRegra.FUTURO) gasto >= limite else gasto <= limite
                ResultadoFaixa(f, realizado, meta, dentro)
            }
        return ResultadoRegra(receitas, faixas)
    }

    /** Despesas (saídas não-transferência) por grupo no período, calculadas sobre os lançamentos. */
    fun despesasPorGrupo(
        lancamentos: List<Lancamento>,
        periodo: Periodo,
    ): Map<Id, Money> =
        lancamentos
            .filter { !it.ehTransferencia && it.saida.isPositive && periodo.contem(it.data) }
            .groupBy { it.grupoId }
            .mapValues { (_, ls) -> Money.sum(ls.map { it.saida }) }

    /** Meta configurada da faixa (FR-019; padrão 50/30/20). */
    fun meta(
        faixa: FaixaRegra,
        config: ConfigUsuario,
    ): Int =
        when (faixa) {
            FaixaRegra.NECESSIDADES -> config.metaNecessidadesPct
            FaixaRegra.DESEJOS -> config.metaDesejosPct
            FaixaRegra.FUTURO -> config.metaFuturoPct
            FaixaRegra.NENHUMA -> 0
        }
}
