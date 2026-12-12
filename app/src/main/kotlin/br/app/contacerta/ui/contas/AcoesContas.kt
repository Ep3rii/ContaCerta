package br.app.contacerta.ui.contas

import br.app.contacerta.domain.model.Id

/** Destinos alcançados a partir da aba Contas. */
data class AcoesContas(
    /** Extrato de uma conta: a lista só com os lançamentos dela. */
    val onAbrirLancamentos: (Id) -> Unit = {},
    val onEditarConta: (Id?) -> Unit = {},
    val onMovimento: () -> Unit = {},
    val onTransferir: () -> Unit = {},
    val onFaturas: (Id) -> Unit = {},
)
