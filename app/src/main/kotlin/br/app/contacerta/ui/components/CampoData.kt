package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.LocalDate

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
