package br.app.contacerta.ui.mais

/** Destinos da aba Mais. */
data class AcoesMais(
    val onImportar: () -> Unit = {},
    val onExportar: () -> Unit = {},
    val onCategorias: () -> Unit = {},
    val onGrupos: () -> Unit = {},
    val onMetas: () -> Unit = {},
    val onConta: () -> Unit = {},
    val onSeguranca: () -> Unit = {},
    val onSobre: () -> Unit = {},
)
