package br.app.contacerta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow

@Composable
internal fun LinhaClicavel(
    rotulo: String,
    valor: String,
    erro: String?,
    papel: Role,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    LinhaFormulario(rotulo, erro, modifier.clickable(role = papel, onClick = onClick).semantics { erro?.let { error(it) } }) { m ->
        Row(m, verticalAlignment = Alignment.CenterVertically) {
            Text(valor, style = estiloValor(), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
