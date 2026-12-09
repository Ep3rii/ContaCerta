package br.app.contacerta.ui.components

/** Botão de uma [Janela]. [perigo] usa a cor de erro; [tag] identifica o botão nos testes. */
class AcaoJanela(
    val texto: String,
    val onClick: () -> Unit,
    val tag: String = "",
    val ativo: Boolean = true,
    val perigo: Boolean = false,
)
