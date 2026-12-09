package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Cartão que é uma opção, com título e explicação; tocar já escolhe. */
@Composable
fun CartaoOpcao(
    titulo: String,
    descricao: String,
    onEscolher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Cartao(Modifier.fillMaxWidth().selectable(selected = false, role = Role.RadioButton, onClick = onEscolher).then(modifier)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RadioButton(selected = false, onClick = null)
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                TextoApoio(descricao)
            }
        }
    }
}
