package br.app.contacerta.ui.mais

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector

/** Item da tela "Mais". */
internal class ItemMais(
    @StringRes val titulo: Int,
    @StringRes val descricao: Int,
    val icone: ImageVector,
    val tag: String,
    val onClick: () -> Unit,
)
