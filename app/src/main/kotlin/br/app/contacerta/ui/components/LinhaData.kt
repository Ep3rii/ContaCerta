package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.LocalDate

/** Linha de data `dd/mm/aaaa` que abre o calendário. */
@Composable
fun LinhaData(
    rotulo: String,
    data: LocalDate?,
    erro: String?,
    onDataChange: (LocalDate) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    LinhaClicavel(rotulo, data?.let(DataBr::formatar) ?: stringResource(R.string.form_escolher), erro, Role.Button) { aberto = true }
    if (aberto) DialogoData(data, onDataChange) { aberto = false }
}
