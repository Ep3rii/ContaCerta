package br.app.contacerta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** Item de um cartão que abre outra tela: [icone] opcional, título, [detalhe] opcional e a seta. */
@Composable
fun LinhaNavegacao(
    titulo: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detalhe: String? = null,
    icone: ImageVector? = null,
    perigo: Boolean = false,
) {
    val erro = MaterialTheme.colorScheme.error
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier.clickable(onClick = onClick).fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        icone?.let { Icon(it, contentDescription = null, tint = if (perigo) erro else suave) }
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge, color = if (perigo) erro else MaterialTheme.colorScheme.onSurface)
            detalhe?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = suave) }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = suave)
    }
}
