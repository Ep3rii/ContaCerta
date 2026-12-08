package br.app.contacerta.ui.components

import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import kotlinx.datetime.LocalDate

private const val MILIS_POR_DIA = 86_400_000L

/** Escolhe a primeira e a última data de um período. Com uma data só, o período é aquele dia. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoIntervalo(
    atual: ClosedRange<LocalDate>?,
    onDatas: (LocalDate, LocalDate) -> Unit,
    onFechar: () -> Unit,
) {
    // Datas fora dos anos do calendário não podem vir marcadas.
    val inicial =
        atual?.takeIf {
            it.start.year in DatePickerDefaults.YearRange &&
                it.endInclusive.year in DatePickerDefaults.YearRange
        }
    val estado =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = inicial?.start?.millis(),
            initialSelectedEndDateMillis = inicial?.endInclusive?.millis(),
        )
    DatePickerDialog(
        onDismissRequest = onFechar,
        confirmButton = {
            TextButton(
                onClick = {
                    estado.selectedStartDateMillis?.let { onDatas(data(it), data(estado.selectedEndDateMillis ?: it)) }
                    onFechar()
                },
                enabled = estado.selectedStartDateMillis != null,
                modifier = Modifier.testTag(TagsPeriodo.DATAS_OK),
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onFechar) { Text(stringResource(R.string.cancelar)) } },
    ) { DateRangePicker(state = estado, modifier = Modifier.weight(1f)) }
}

private fun LocalDate.millis(): Long = toEpochDays() * MILIS_POR_DIA

private fun data(millis: Long): LocalDate = LocalDate.fromEpochDays(millis / MILIS_POR_DIA)
