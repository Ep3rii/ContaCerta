package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.model.Subcategoria

/** Ações da página de uma categoria. */
data class AcoesCategoria(
    val onAlterar: ((FormCategoria) -> FormCategoria) -> Unit = {},
    val onSalvar: () -> Unit = {},
    val onExcluir: () -> Unit = {},
    val onNovaSubcategoria: () -> Unit = {},
    val onSubcategoria: (Subcategoria) -> Unit = {},
    val onVoltar: () -> Unit = {},
)
