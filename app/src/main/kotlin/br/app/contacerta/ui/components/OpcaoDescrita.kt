package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Escolha com título e explicação, para janelas com caminhos diferentes. [perigo] usa a cor de erro no título. */
@Composable
fun OpcaoDescrita(
    titulo: String,
    descricao: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    perigo: Boolean = false,
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Column(Modifier.fillMaxWidth()) {
            Text(titulo, color = if (perigo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            TextoApoio(descricao)
        }
    }
}
