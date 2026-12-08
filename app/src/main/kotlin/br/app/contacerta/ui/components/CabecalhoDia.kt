package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** Cabeçalho de dia, ex.: "Terça-feira, 10/03/2026". */
@Composable
internal fun CabecalhoDia(data: LocalDate) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Text(
            "${DIAS_DA_SEMANA.getValue(data.dayOfWeek)}, ${DataBr.formatar(data)}",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).semantics { heading() },
        )
    }
}

private val DIAS_DA_SEMANA =
    mapOf(
        DayOfWeek.MONDAY to "Segunda-feira",
        DayOfWeek.TUESDAY to "Terça-feira",
        DayOfWeek.WEDNESDAY to "Quarta-feira",
        DayOfWeek.THURSDAY to "Quinta-feira",
        DayOfWeek.FRIDAY to "Sexta-feira",
        DayOfWeek.SATURDAY to "Sábado",
        DayOfWeek.SUNDAY to "Domingo",
    )
