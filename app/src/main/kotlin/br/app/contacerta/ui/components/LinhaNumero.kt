package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Rótulo à esquerda e quantidade à direita, dentro de um cartão. */
@Composable
fun LinhaNumero(
    rotulo: String,
    valor: Int,
    destaque: Boolean = false,
) {
    val estilo = if (destaque) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(rotulo, style = estilo, modifier = Modifier.weight(1f))
        Text(valor.toString(), style = estilo)
    }
}
