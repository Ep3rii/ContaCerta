package br.app.contacerta.ui.categorias

import br.app.contacerta.domain.calc.Alerta
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.Money

/** Estado da aba 50/30/20 (US6): regra 50/30/20, alertas e despesas por categoria. */
data class CategoriasUiState(
    val carregando: Boolean = true,
    val periodo: Periodo = Periodo.TODOS,
    val anos: List<Int> = emptyList(),
    val regra: ResultadoRegra = ResultadoRegra(Money.ZERO, emptyList()),
    val alertas: List<Alerta> = emptyList(),
    val despesas: List<TotalCategoria> = emptyList(),
    val erro: Boolean = false,
) {
    /** Total das despesas por categoria (base dos percentuais do ranking). */
    val totalDespesas: Money get() = Money.sum(despesas.map { it.valor })
}
