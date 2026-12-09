package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Opção em forma de pílula, para escolher uma entre poucas (spec 003). */
@Composable
fun Pilula(
    texto: String,
    ativa: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    Surface(
        selected = ativa,
        onClick = onClick,
        shape = CircleShape,
        color = if (ativa) c.secondary else c.surfaceContainerLowest,
        contentColor = if (ativa) c.onSecondary else c.onSurface,
        border = BorderStroke(1.dp, if (ativa) c.secondary else c.outlineVariant),
        modifier = modifier.semantics { role = Role.RadioButton },
    ) {
        Box(Modifier.heightIn(min = 40.dp).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            LinhaUnica(texto, MaterialTheme.typography.labelLarge)
        }
    }
}
