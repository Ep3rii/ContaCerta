package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.app.contacerta.ui.navigation.Destino

/** Aba da barra inferior. */
@Composable
internal fun AbaNavegacao(
    destino: Destino,
    selecionada: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val cor = if (selecionada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier
            .selectable(selected = selecionada, role = Role.Tab, onClick = onClick)
            .testTag(destino.tag)
            .heightIn(min = 72.dp)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Icon(destino.icone, contentDescription = null, tint = cor)
        // Com fonte ampliada (FR-037) o rótulo encolhe até caber, sem cortar no meio da palavra.
        Text(
            stringResource(destino.rotulo),
            color = cor,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            softWrap = false,
            // O mínimo também é multiplicado pela escala da fonte do sistema; 4sp cabe em 200%.
            autoSize = TextAutoSize.StepBased(minFontSize = 4.sp, maxFontSize = 11.sp),
        )
    }
}
