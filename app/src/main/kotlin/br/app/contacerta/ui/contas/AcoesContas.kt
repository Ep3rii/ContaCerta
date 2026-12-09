package br.app.contacerta.ui.contas

import br.app.contacerta.domain.model.Id

/** Destinos alcançados a partir da aba Contas. */
data class AcoesContas(
    val onAbrirLancamentos: () -> Unit = {},
    val onEditarConta: (Id?) -> Unit = {},
    val onMovimento: () -> Unit = {},
    val onTransferir: () -> Unit = {},
    val onSincronizacao: () -> Unit = {},
    val onFaturas: (Id) -> Unit = {},
)
