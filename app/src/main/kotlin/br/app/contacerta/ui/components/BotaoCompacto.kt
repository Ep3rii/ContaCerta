package br.app.contacerta.ui.components

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Ação principal do tamanho do texto, para ficar ao lado de outra. */
@Composable
fun BotaoCompacto(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(onClick = onClick, modifier = modifier) { Text(texto) }
}
