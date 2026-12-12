package br.app.contacerta.ui.onboarding

/** Ações da etapa de escolha dos bancos. */
data class AcoesBancos(
    val onAlternar: (String) -> Unit = {},
    val onMarcarTodos: () -> Unit = {},
    val onVoltar: () -> Unit = {},
    val onContinuar: () -> Unit = {},
)
