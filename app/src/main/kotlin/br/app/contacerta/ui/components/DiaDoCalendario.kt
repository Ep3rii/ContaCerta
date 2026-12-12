package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Periodo
import kotlinx.datetime.LocalDate

/**
 * Um dia do [Calendario]: círculo cheio se marcado e faixa clara no meio de um intervalo. Hoje fica em negrito na cor da
 * marca, sem círculo, para não parecer uma data escolhida (spec 020).
 */
@Composable
internal fun DiaDoCalendario(
    dia: LocalDate,
    marcado: Boolean,
    noMeio: Boolean,
    hoje: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cor = MaterialTheme.colorScheme.primary
    val rotulo = Periodo.entre(dia, dia).rotulo()
    val descricaoHoje = stringResource(R.string.calendario_hoje)
    Box(
        modifier
            .aspectRatio(1f)
            .background(if (noMeio) cor.copy(alpha = 0.12f) else Color.Transparent)
            .padding(2.dp)
            .clip(CircleShape)
            .background(if (marcado) cor else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = if (hoje) descricaoHoje.format(rotulo) else rotulo
                selected = marcado
            }.testTag("calendario_$dia"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${dia.day}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (marcado || hoje) FontWeight.Bold else FontWeight.Normal,
            color =
                when {
                    marcado -> MaterialTheme.colorScheme.onPrimary
                    hoje -> cor
                    else -> MaterialTheme.colorScheme.onSurface
                },
        )
    }
}
