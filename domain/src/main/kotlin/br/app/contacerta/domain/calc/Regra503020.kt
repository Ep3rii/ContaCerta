package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money

/** Uma faixa da regra 50/30/20 no período (FR-019). */
data class ResultadoFaixa(
    val faixa: FaixaRegra,
    /** Soma das saídas (sem transferências) dos grupos desta faixa. */
    val realizado: Money,
    /** Meta em pontos percentuais (ex.: 50). */
    val meta: Int,
    /** Necessidades e Desejos: realizado ≤ meta; Futuro: realizado ≥ meta. */
    val dentroDaMeta: Boolean,
)

/** Resultado da regra M1. Sem receitas no período, [faixas] fica vazio e a tela mostra o aviso (US6-2). */
data class ResultadoRegra(
    val receitas: Money,
    val faixas: List<ResultadoFaixa>,
) {
    /** `true` quando não há receitas para servir de base (US6-2). */
    val semReceitas: Boolean get() = !receitas.isPositive

    /**
     * Valor da meta em reais: o máximo para Necessidades e Desejos (arredondado para baixo) e o mínimo para
     * Futuro (para cima), para que atingir esse valor signifique sempre estar dentro da meta.
     */
    fun valorMeta(f: ResultadoFaixa): Money {
        val (inteiro, resto) = (receitas.cents.toBigInteger() * f.meta.toBigInteger()).divideAndRemainder(CEM)
        val cents = inteiro.toLong()
        return Money(if (f.faixa == FaixaRegra.FUTURO && resto.signum() > 0) cents + 1 else cents)
    }

    /** Quanto passou da meta (Necessidades e Desejos) ou quanto falta para ela (Futuro); zero se dentro da meta. */
    fun diferenca(f: ResultadoFaixa): Money =
        when {
            f.dentroDaMeta -> Money.ZERO
            f.faixa == FaixaRegra.FUTURO -> valorMeta(f) - f.realizado
            else -> f.realizado - valorMeta(f)
        }

    private companion object {
        val CEM = 100.toBigInteger()
    }

    /** Faixa pelo tipo, se calculada. */
    fun faixa(f: FaixaRegra): ResultadoFaixa? = faixas.firstOrNull { it.faixa == f }
}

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
