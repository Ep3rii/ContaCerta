package br.app.contacerta.ui.sincronizacao

/** Ações da tela. */
data class AcoesSincronizacao(
    val onCriar: () -> Unit = {},
    val onJaTenho: () -> Unit = {},
    val onAtualizar: () -> Unit = {},
    val onManter: () -> Unit = {},
    val onAceitarExclusoes: () -> Unit = {},
    val onDigitarSenha: () -> Unit = {},
    val onTrocarArquivo: () -> Unit = {},
    val onTrocarSenha: () -> Unit = {},
    val onDesligar: () -> Unit = {},
    val onVoltar: () -> Unit = {},
)
