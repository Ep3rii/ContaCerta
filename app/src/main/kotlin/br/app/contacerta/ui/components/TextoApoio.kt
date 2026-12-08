package br.app.contacerta.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign

/** Explicação ou detalhe, menor e mais suave que o texto corrido. */
@Composable
fun TextoApoio(
    texto: String,
    modifier: Modifier = Modifier,
    alinhamento: TextAlign = TextAlign.Unspecified,
) {
    Text(
        texto,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = alinhamento,
        modifier = modifier,
    )
}
