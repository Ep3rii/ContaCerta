package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Money

/** Alertas do período (regra A1, FR-020). Os textos ficam na interface; aqui só os dados. */
sealed interface Alerta {
    /** Despesas acima das receitas, inclusive sem receitas (D5): [diferenca] = despesas − receitas. */
    data class GastouAMais(
        val diferenca: Money,
    ) : Alerta

    /** Receitas maiores ou iguais às despesas: quanto sobrou (o resultado). */
    data class Sobrou(
        val valor: Money,
    ) : Alerta

    /** Maior categoria de despesa e sua participação nas despesas do período. */
    data class MaiorCategoria(
        val nome: String,
        val valor: Money,
        val totalDespesas: Money,
    ) : Alerta

    /** Futuro abaixo da meta (só com receitas). */
    data class FuturoAbaixo(
        val realizado: Money,
        val receitas: Money,
        val meta: Int,
    ) : Alerta

    /** Necessidades acima da meta (só com receitas). */
    data class NecessidadesAcima(
        val realizado: Money,
        val receitas: Money,
        val meta: Int,
    ) : Alerta

    /** Nada a destacar no período. */
    data object Neutro : Alerta
}
