package br.app.contacerta.ui.visaogeral

import br.app.contacerta.domain.calc.GraficoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.relatorio.RelatorioDoPeriodo

/** Estado da visão geral do período (US2). */
data class VisaoGeralUiState(
    val carregando: Boolean = true,
    val periodo: Periodo = Periodo.TODOS,
    val anos: List<Int> = emptyList(),
    val resumo: Resumo = Resumo.VAZIO,
    val grafico: GraficoPeriodo? = null,
    /** As 7 maiores categorias de despesa e "Outras" (regra R3). */
    val categorias: List<TotalCategoria> = emptyList(),
    /** Despesas por forma de transação, da maior para a menor (spec 006). */
    val formas: List<Pair<FormaTransacao?, Money>> = emptyList(),
    val erro: Boolean = false,
    /** Comparação, receitas, contas, maiores gastos, médias e compromissos (spec 014). */
    val relatorio: RelatorioDoPeriodo = RelatorioDoPeriodo.VAZIO,
    /** Regra 50/30/20 do período (spec 014). */
    val regra: ResultadoRegra? = null,
) {
    /**
     * Nenhum lançamento em nenhum período: a tela inteira mostra o estado vazio explicativo. Um período sem
     * lançamentos, com dados em outros, mostra os indicadores zerados e o gráfico vazio (US2-3).
     */
    val vazio: Boolean get() = !carregando && !erro && anos.isEmpty()

    /** Período sem despesas: o cartão de categorias mostra o estado vazio (US2-5). */
    val semDespesas: Boolean get() = categorias.isEmpty()
}
