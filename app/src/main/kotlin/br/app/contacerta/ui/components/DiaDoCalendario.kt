package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.app.contacerta.domain.calc.Periodo
import kotlinx.datetime.LocalDate

/** Um dia do [Calendario]: círculo cheio se marcado, faixa clara no meio de um intervalo e contorno no dia de hoje. */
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
    Box(
        modifier
            .aspectRatio(1f)
            .background(if (noMeio) cor.copy(alpha = 0.12f) else Color.Transparent)
            .padding(2.dp)
            .clip(CircleShape)
            .background(if (marcado) cor else Color.Transparent)
            .then(if (hoje && !marcado) Modifier.border(1.dp, cor, CircleShape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = Periodo.entre(dia, dia).rotulo()
                selected = marcado
            }.testTag("calendario_$dia"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${dia.day}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (marcado || hoje) FontWeight.SemiBold else FontWeight.Normal,
            color = if (marcado) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
