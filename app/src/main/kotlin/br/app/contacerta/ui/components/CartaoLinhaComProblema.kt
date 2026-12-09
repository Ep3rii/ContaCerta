package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Uma linha que ficou de fora da importação, na revisão (spec 011): onde está, a descrição e o motivo. Corrigida, mostra
 * a [correcao] e a borda verde; o botão alterna entre corrigir e voltar a ignorar.
 */
@Composable
fun CartaoLinhaComProblema(
    onde: String,
    descricao: String,
    motivo: String,
    correcao: String?,
    rotuloAcao: String,
    onAcao: () -> Unit,
    tag: String,
) {
    val c = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = c.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (correcao != null) c.primary else c.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(onde, style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                LinhaUnica(descricao, MaterialTheme.typography.bodyLarge)
                Text(
                    correcao ?: motivo,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (correcao != null) c.primary else c.error,
                )
            }
            BotaoTexto(rotuloAcao, onAcao)
        }
    }
}
