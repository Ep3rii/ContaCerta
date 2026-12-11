package br.app.contacerta.ui.components

/** Ações sobre o mês do resumo do Início (spec 014, US2). */
data class AcoesMes(
    val onMover: (Int) -> Unit = {},
    val onMes: (Int) -> Unit = {},
    val onAno: (Int) -> Unit = {},
    val onMesAtual: () -> Unit = {},
)
