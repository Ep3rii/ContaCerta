package br.app.contacerta.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.contas.ContasUiState
import br.app.contacerta.ui.contas.TagsContas

/** Título da aba Contas, com o saldo total e os botões de ordenar e criar. */
@Composable
internal fun CabecalhoContas(
    estado: ContasUiState,
    onReordenar: () -> Unit,
    onNova: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.nav_contas),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val texto = MaterialTheme.typography.bodyMedium
                Text(stringResource(R.string.contas_saldo_total), style = texto, color = c.onSurfaceVariant)
                ValorMonetario(estado.saldoTotal, textStyle = texto.copy(fontWeight = FontWeight.SemiBold), umaLinha = true)
            }
        }
        if (estado.ativas.size > 1) {
            IconButton(onClick = onReordenar, modifier = Modifier.testTag(TagsContas.REORDENAR)) {
                Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.contas_reordenar))
            }
        }
        OutlinedIconButton(
            onClick = onNova,
            colors = IconButtonDefaults.outlinedIconButtonColors(containerColor = c.surfaceContainerLowest, contentColor = c.onSurface),
            border = BorderStroke(1.dp, c.outlineVariant),
            modifier = Modifier.testTag(TagsContas.NOVA),
        ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.contas_nova)) }
    }
}
