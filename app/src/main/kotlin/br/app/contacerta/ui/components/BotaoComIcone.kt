package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

/** Ação com contorno, ícone e texto, na largura toda. */
@Composable
internal fun BotaoComIcone(
    texto: Int,
    icone: ImageVector,
    tag: String,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = c.surfaceContainerLowest, contentColor = c.tertiary),
        border = BorderStroke(1.dp, c.outlineVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(tag),
    ) {
        // O ícone cresce com a fonte, até 1,5x, para não sumir ao lado do texto ampliado (spec 018, A9).
        val escala = LocalDensity.current.fontScale.coerceIn(1f, AMPLIACAO_ICONE)
        Icon(icone, contentDescription = null, modifier = Modifier.size(20.dp * escala))
        Text(stringResource(texto), modifier = Modifier.padding(start = 8.dp))
    }
}

/** Até quanto o ícone acompanha a fonte do sistema. */
private const val AMPLIACAO_ICONE = 1.5f
