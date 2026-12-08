package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money

/** Resultado da regra M1. Sem receitas no período, [faixas] fica vazio e a tela mostra o aviso (US6-2). */
data class ResultadoRegra(
    val receitas: Money,
    val faixas: List<ResultadoFaixa>,
    /** Parte de Futuro que veio de transferências, e não de despesas; negativa quando há mais resgates. */
    val guardado: Money = Money.ZERO,
) {
    /** `true` quando não há receitas para servir de base (US6-2). */
    val semReceitas: Boolean get() = !receitas.isPositive

    /** Despesas do período mais o dinheiro guardado: a soma de todas as faixas, inclusive fora da regra. */
    fun totalDestinado(totalDespesas: Money): Money = totalDespesas + guardado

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
