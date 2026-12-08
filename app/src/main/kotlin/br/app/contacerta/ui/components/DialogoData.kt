package br.app.contacerta.ui.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import kotlinx.datetime.LocalDate

/** Calendário para escolher uma data; abre em [data]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoData(
    data: LocalDate?,
    onDataChange: (LocalDate) -> Unit,
    onFechar: () -> Unit,
) {
    val estado = rememberDatePickerState(initialSelectedDateMillis = data?.let { it.toEpochDays() * MILIS_POR_DIA })
    DatePickerDialog(
        onDismissRequest = onFechar,
        confirmButton = {
            TextButton(onClick = {
                estado.selectedDateMillis?.let { onDataChange(LocalDate.fromEpochDays((it / MILIS_POR_DIA).toInt())) }
                onFechar()
            }) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onFechar) { Text(stringResource(R.string.cancelar)) } },
    ) { DatePicker(state = estado) }
}

private const val MILIS_POR_DIA = 86_400_000L
