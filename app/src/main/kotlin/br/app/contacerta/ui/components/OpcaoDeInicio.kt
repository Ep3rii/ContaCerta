package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Uma forma de começar a usar o app, num cartão que inteiro é o botão. [recomendada] ganha a borda verde e o selo; o
 * [conteudo] mostra o que vem junto.
 */
@Composable
fun OpcaoDeInicio(
    titulo: String,
    descricao: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ativo: Boolean = true,
    recomendada: String? = null,
    conteudo: @Composable ColumnScope.() -> Unit = {},
) {
    val c = MaterialTheme.colorScheme
    val interacao = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        enabled = ativo,
        interactionSource = interacao,
        shape = MaterialTheme.shapes.large,
        color = c.surfaceContainerLowest,
        border = BorderStroke(if (recomendada != null) 2.dp else 1.dp, if (recomendada != null) c.primary else c.outlineVariant),
        modifier = modifier.fillMaxWidth().escalaAoTocar(interacao),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            recomendada?.let { Selo(it, aviso = false) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(titulo, style = MaterialTheme.typography.titleMedium)
                    Text(descricao, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = c.onSurfaceVariant)
            }
            conteudo()
        }
    }
}
