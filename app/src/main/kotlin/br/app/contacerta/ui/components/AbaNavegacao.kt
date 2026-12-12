package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import br.app.contacerta.ui.navigation.Destino

/** Aba da barra inferior. */
@Composable
internal fun AbaNavegacao(
    destino: Destino,
    selecionada: Boolean,
    tamanho: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val cor = if (selecionada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier
            .selectable(selected = selecionada, role = Role.Tab, onClick = onClick)
            .testTag(destino.tag)
            .heightIn(min = 72.dp)
            .padding(horizontal = MARGEM_DA_ABA),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Icon(destino.icone, contentDescription = null, tint = cor)
        // Com fonte ampliada (FR-037), todas as abas usam o mesmo [tamanho], calculado pela barra (spec 018, A6).
        Text(
            stringResource(destino.rotulo),
            color = cor,
            style = MaterialTheme.typography.labelSmall,
            fontSize = tamanho,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Margem de cada lado da aba. */
internal val MARGEM_DA_ABA: Dp = 2.dp
