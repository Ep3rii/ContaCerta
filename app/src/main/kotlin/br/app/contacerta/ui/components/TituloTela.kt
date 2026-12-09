package br.app.contacerta.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/** Título grande no corpo da tela. */
@Composable
fun TituloTela(
    texto: String,
    modifier: Modifier = Modifier,
) {
    Text(texto, style = MaterialTheme.typography.headlineSmall, modifier = modifier.semantics { heading() })
}
