package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.inicio.TagsInicio
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Mostra se a sincronização está ligada; tocar abre a tela dela. */
@Composable
internal fun SeloNuvem(
    ligada: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag(TagsInicio.NUVEM),
    ) {
        Row(
            Modifier.heightIn(min = 32.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val cor = if (ligada) LocalCoresMarca.current.logoSinal else MaterialTheme.colorScheme.outline
            Box(Modifier.size(8.dp).background(cor, CircleShape))
            Text(
                stringResource(if (ligada) R.string.inicio_nuvem_ligada else R.string.inicio_so_aparelho),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}
