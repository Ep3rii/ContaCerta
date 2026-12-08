package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.FaixaRegra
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
