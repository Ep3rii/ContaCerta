package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.FaixaRegra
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

/**
 * Regra A1, nesta ordem: (a) gastou a mais (também com receitas zeradas — divergência D5) ou sobrou (com
 * receitas); (b) maior categoria de despesa; (c) Futuro abaixo da meta e (d) Necessidades acima da meta, só
 * quando há receitas; (e) mensagem neutra se nenhum se aplicar.
 */
object Alertas {
    /** Gera os alertas a partir do [resumo] (R1), da [regra] (M1) e das [despesasPorCategoria] já ordenadas (R3). */
    fun gerar(
        resumo: Resumo,
        regra: ResultadoRegra,
        despesasPorCategoria: List<TotalCategoria>,
    ): List<Alerta> {
        val alertas = mutableListOf<Alerta>()
        when {
            resumo.despesas > resumo.receitas -> alertas += Alerta.GastouAMais(resumo.despesas - resumo.receitas)
            resumo.receitas.isPositive -> alertas += Alerta.Sobrou(resumo.resultado)
        }
        despesasPorCategoria.firstOrNull()?.let {
            alertas += Alerta.MaiorCategoria(it.nome, it.valor, RankingCategorias.total(despesasPorCategoria))
        }
        if (!regra.semReceitas) {
            regra.faixa(FaixaRegra.FUTURO)?.takeIf { !it.dentroDaMeta }?.let {
                alertas +=
                    Alerta.FuturoAbaixo(it.realizado, regra.receitas, it.meta)
            }
            regra.faixa(FaixaRegra.NECESSIDADES)?.takeIf { !it.dentroDaMeta }?.let {
                alertas += Alerta.NecessidadesAcima(it.realizado, regra.receitas, it.meta)
            }
        }
        return alertas.ifEmpty { listOf(Alerta.Neutro) }
    }
}
