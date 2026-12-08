package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.FaixaRegra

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
