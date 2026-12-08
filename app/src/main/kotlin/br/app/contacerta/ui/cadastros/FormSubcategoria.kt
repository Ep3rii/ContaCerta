package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.model.Id

/** Formulário de subcategoria (FR-014). */
data class FormSubcategoria(
    val id: Id? = null,
    val categoriaId: Id,
    val nome: String = "",
    val arquivada: Boolean = false,
    val erro: ErroCadastro? = null,
)
