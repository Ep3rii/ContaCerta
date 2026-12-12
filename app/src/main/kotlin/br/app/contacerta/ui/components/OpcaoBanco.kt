package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Um banco da lista sugerida para marcar na primeira abertura (spec 016): bolinha na cor do banco, nome e caixa. */
@Composable
fun OpcaoBanco(
    nome: String,
    cor: Int,
    marcado: Boolean,
    onAlternar: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(marcado, role = Role.Checkbox, onValueChange = { onAlternar() })
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp)
            .testTag("banco_$nome"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(32.dp).background(Color(cor), CircleShape), contentAlignment = Alignment.Center) {
            Text(nome.take(1), style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
        Text(nome, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        // A linha inteira alterna; a caixa só mostra o estado.
        Checkbox(checked = marcado, onCheckedChange = null)
    }
}
