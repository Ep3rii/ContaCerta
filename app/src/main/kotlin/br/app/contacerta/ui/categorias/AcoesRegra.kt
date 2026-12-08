package br.app.contacerta.ui.categorias

import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.components.AcoesPeriodo

/** Destinos e ações da aba 50/30/20. */
data class AcoesRegra(
    val onAbrirCategoria: (Id) -> Unit = {},
    val onAjustarMetas: () -> Unit = {},
    val onNovaSaida: () -> Unit = {},
    val onTentarNovamente: () -> Unit = {},
    val periodo: AcoesPeriodo = AcoesPeriodo(),
)
