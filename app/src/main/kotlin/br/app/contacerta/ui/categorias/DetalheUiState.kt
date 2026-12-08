package br.app.contacerta.ui.categorias

import br.app.contacerta.domain.calc.DetalheCategoria
import br.app.contacerta.domain.calc.ItemDetalhe
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.Money

/** Estado do detalhe de uma categoria (FR-021). */
data class DetalheUiState(
    val carregando: Boolean = true,
    val nome: String = "",
    val periodo: Periodo = Periodo.TODOS,
    val itens: List<ItemDetalhe> = emptyList(),
) {
    val total: Money get() = DetalheCategoria.total(itens)
}
