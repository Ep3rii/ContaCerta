package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.model.TipoConta

/** Ações do formulário de conta. */
data class AcoesContaEdit(
    val alterar: ((ContaEditUiState) -> ContaEditUiState) -> Unit = {},
    val escolherTipo: (TipoConta) -> Unit = {},
    val salvar: () -> Unit = {},
    val pedirExclusao: () -> Unit = {},
)
