package br.app.contacerta.ui.seguranca

/** Ações da tela. */
data class AcoesSeguranca(
    val onBloqueio: (Boolean) -> Unit = {},
    val onTempo: (Int) -> Unit = {},
    val onOcultar: (Boolean) -> Unit = {},
    val onGerarBackup: () -> Unit = {},
    val onRestaurar: () -> Unit = {},
    val onRecuperar: () -> Unit = {},
    val onApagar: () -> Unit = {},
    val onVoltar: () -> Unit = {},
)
