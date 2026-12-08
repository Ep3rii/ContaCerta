package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.model.Categoria

/** Ações da lista de categorias. */
data class AcoesListaCategorias(
    val onAba: (AbaCategorias) -> Unit = {},
    val onNova: () -> Unit = {},
    val onAbrir: (Categoria) -> Unit = {},
    val onVoltar: () -> Unit = {},
)
