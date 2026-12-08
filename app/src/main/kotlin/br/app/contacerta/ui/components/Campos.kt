package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.LocalDate

private const val MILIS_POR_DIA = 86_400_000L

/** "999.999.999.999,99" tem 18 caracteres; acima disso nenhum valor é aceito pela validação. */
private const val MAX_CARACTERES_VALOR = 18

/**
 * Campo de valor que aceita vírgula decimal (FR-005). O texto é interpretado por `MoedaBr` ao salvar.
 * Com [permiteNegativo], aceita um "-" no início (ex.: saldo inicial de uma conta no vermelho).
 */
@Composable
fun CampoMoeda(
    texto: String,
    onTextoChange: (String) -> Unit,
    rotulo: String,
    erro: String?,
    modifier: Modifier = Modifier,
    permiteNegativo: Boolean = false,
) {
    OutlinedTextField(
        value = texto,
        onValueChange = { novo ->
            val sinal = if (permiteNegativo && novo.trimStart().startsWith("-")) "-" else ""
            onTextoChange(sinal + filtrarValor(novo))
        },
        label = { Text(rotulo) },
        prefix = { Text("R$ ") },
        isError = erro != null,
        supportingText = erro?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Mantém só o que pode fazer parte de um valor: algarismos, vírgula e ponto. */
internal fun filtrarValor(texto: String): String = texto.filter { it.isDigit() || it == ',' || it == '.' }.take(MAX_CARACTERES_VALOR)

/** Campo de data `dd/mm/aaaa` com seletor de calendário. Datas são de calendário, sem fuso. */
@Composable
fun CampoData(
    data: LocalDate?,
    onDataChange: (LocalDate) -> Unit,
    rotulo: String,
    erro: String?,
    modifier: Modifier = Modifier,
    onLimpar: (() -> Unit)? = null,
) {
    var aberto by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = data?.let(DataBr::formatar).orEmpty(),
        onValueChange = {},
        readOnly = true,
        label = { Text(rotulo) },
        isError = erro != null,
        supportingText = erro?.let { { Text(it) } },
        trailingIcon = {
            Row {
                if (onLimpar != null && data != null) {
                    IconButton(onClick = onLimpar) {
                        Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.limpar_data, rotulo))
                    }
                }
                IconButton(onClick = { aberto = true }) {
                    Icon(Icons.Filled.DateRange, contentDescription = stringResource(R.string.selecionar_data))
                }
            }
        },
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
    if (aberto) DialogoData(data, onDataChange) { aberto = false }
}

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
