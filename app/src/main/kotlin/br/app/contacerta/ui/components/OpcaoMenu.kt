package br.app.contacerta.ui.components

/** Item de um [MenuIcone]; a [tag] identifica o item nos testes e [perigo] marca uma ação destrutiva. */
class OpcaoMenu(
    val texto: String,
    val tag: String = "",
    val perigo: Boolean = false,
    val onClick: () -> Unit,
)
