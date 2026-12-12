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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.SelecaoDeDatas
import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.LocalDate

/**
 * Os campos De e Até do período personalizado (spec 020). O campo que recebe o próximo toque no calendário fica com a
 * borda em destaque; tocar num deles passa o destaque para ele.
 */
@Composable
fun CamposDeDatas(
    selecao: SelecaoDeDatas,
    onDe: () -> Unit,
    onAte: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Campo(R.string.datas_de, selecao.inicio, !selecao.editandoFim, onDe, TagsPeriodo.DATAS_DE, Modifier.weight(1f))
        Campo(R.string.datas_ate, selecao.fim, selecao.editandoFim, onAte, TagsPeriodo.DATAS_ATE, Modifier.weight(1f))
    }
}

@Composable
private fun Campo(
    rotulo: Int,
    data: LocalDate?,
    ativo: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier,
) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (ativo) c.primary.copy(alpha = 0.08f) else c.surfaceContainerLowest,
        border = BorderStroke(if (ativo) 2.dp else 1.dp, if (ativo) c.primary else c.outlineVariant),
        modifier = modifier.testTag(tag).semantics { selected = ativo },
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(stringResource(rotulo), style = MaterialTheme.typography.labelMedium, color = if (ativo) c.primary else c.onSurfaceVariant)
            Text(
                data?.let(DataBr::formatar) ?: stringResource(R.string.datas_escolher),
                style = MaterialTheme.typography.bodyLarge,
                color = if (data == null) c.onSurfaceVariant else c.onSurface,
            )
        }
    }
}
