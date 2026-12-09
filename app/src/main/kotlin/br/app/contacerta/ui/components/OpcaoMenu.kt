package br.app.contacerta.ui.components

/** Item de um [MenuIcone]; a [tag] identifica o item nos testes. */
class OpcaoMenu(
    val texto: String,
    val tag: String = "",
    val onClick: () -> Unit,
)
