package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.theme.LocalCoresFinanceiras

/** Abas Entrada, Saída e Transferência do formulário. */
@Composable
internal fun SeletorTipoLancamento(
    atual: TipoLancamento,
    onTipo: (TipoLancamento) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().background(c.surfaceContainerHighest, MaterialTheme.shapes.medium).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(TipoLancamento.ENTRADA, TipoLancamento.SAIDA, TipoLancamento.TRANSFERENCIA).forEach { t ->
            val ativo = t == atual
            Box(
                Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .background(if (ativo) c.surfaceContainerLowest else Color.Transparent)
                    .selectable(selected = ativo, role = Role.Tab) { onTipo(t) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                val cor = if (ativo) corTipo(t) else c.onSurfaceVariant
                LinhaUnica(stringResource(rotuloTipo(t)), MaterialTheme.typography.labelLarge.copy(color = cor))
            }
        }
    }
}

@Composable
internal fun corTipo(tipo: TipoLancamento): Color {
    val cores = LocalCoresFinanceiras.current
    return when (tipo) {
        TipoLancamento.ENTRADA -> cores.entrada
        TipoLancamento.TRANSFERENCIA -> cores.transferencia
        else -> cores.saida
    }
}

private fun rotuloTipo(t: TipoLancamento) =
    when (t) {
        TipoLancamento.ENTRADA -> R.string.tipo_entrada
        TipoLancamento.TRANSFERENCIA -> R.string.tipo_transferencia
        else -> R.string.tipo_saida
    }
