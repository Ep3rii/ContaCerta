package br.app.contacerta.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Explicação ou detalhe, menor e mais suave que o texto corrido. */
@Composable
fun TextoApoio(
    texto: String,
    modifier: Modifier = Modifier,
) {
    Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}
