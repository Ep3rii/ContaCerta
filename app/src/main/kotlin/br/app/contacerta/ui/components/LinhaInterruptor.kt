package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Linha de formulário com interruptor; a linha inteira alterna. [ajuda] aparece abaixo do rótulo. */
@Composable
fun LinhaInterruptor(
    rotulo: String,
    ajuda: String?,
    ligado: Boolean,
    onAlternar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    ativo: Boolean = true,
) {
    val cor = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier
            .toggleable(ligado, enabled = ativo, role = Role.Switch, onValueChange = onAlternar)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = cor)
            ajuda?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cor) }
        }
        Switch(checked = ligado, onCheckedChange = null, enabled = ativo)
    }
}
