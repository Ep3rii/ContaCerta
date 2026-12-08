package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Aviso curto dentro de um cartão, como uma lista vazia. */
@Composable
fun TextoCartao(
    texto: String,
    modifier: Modifier = Modifier,
) {
    Cartao(Modifier.fillMaxWidth()) { Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = modifier.padding(16.dp)) }
}
