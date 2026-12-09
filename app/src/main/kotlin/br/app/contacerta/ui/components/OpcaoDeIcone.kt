package br.app.contacerta.ui.components

import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

/** Ícone que pode ser escolhido; a [descricao] é lida pelo leitor de tela. */
@Composable
fun OpcaoDeIcone(
    icone: ImageVector,
    descricao: String?,
    escolhido: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(selected = escolhido, onClick = onClick, label = { Icon(icone, contentDescription = descricao) }, modifier = modifier)
}
