package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Botão de texto com o sinal de mais, para criar um item. */
@Composable
fun BotaoAdicionar(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Text(texto, modifier = Modifier.padding(start = 4.dp))
    }
}
