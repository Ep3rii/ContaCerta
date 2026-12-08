package br.app.contacerta.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Texto corrido de uma tela ou janela. */
@Composable
fun TextoCorpo(
    texto: String,
    modifier: Modifier = Modifier,
) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = modifier)
}
