package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign

/** Texto de um botão, com uma explicação opcional embaixo. */
@Composable
internal fun TextoDoBotao(
    texto: String,
    detalhe: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(texto)
        detalhe?.let { Text(it, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
    }
}
