package br.app.contacerta.ui.visaogeral

import br.app.contacerta.domain.calc.GraficoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.TotalCategoria

/** Estado da visão geral do período (US2). */
data class VisaoGeralUiState(
    val carregando: Boolean = true,
    val periodo: Periodo = Periodo.TODOS,
    val anos: List<Int> = emptyList(),
    val resumo: Resumo = Resumo.VAZIO,
    val grafico: GraficoPeriodo? = null,
    /** As 7 maiores categorias de despesa e "Outras" (regra R3). */
    val categorias: List<TotalCategoria> = emptyList(),
    val erro: Boolean = false,
) {
    /**
     * Nenhum lançamento em nenhum período: a tela inteira mostra o estado vazio explicativo. Um período sem
     * lançamentos, com dados em outros, mostra os indicadores zerados e o gráfico vazio (US2-3).
     */
    val vazio: Boolean get() = !carregando && !erro && anos.isEmpty()

    /** Período sem despesas: o cartão de categorias mostra o estado vazio (US2-5). */
    val semDespesas: Boolean get() = categorias.isEmpty()
}
