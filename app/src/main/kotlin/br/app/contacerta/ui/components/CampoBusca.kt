package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R

/** Campo de busca com a lupa e, quando há texto, o botão de limpar. */
@Composable
fun CampoBusca(
    texto: String,
    onTexto: (String) -> Unit,
    modifier: Modifier = Modifier,
    rotulo: String = stringResource(R.string.buscar),
) {
    OutlinedTextField(
        value = texto,
        onValueChange = onTexto,
        singleLine = true,
        label = { Text(rotulo) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (texto.isNotEmpty()) BotaoIcone(Icons.Filled.Clear, stringResource(R.string.limpar_busca), { onTexto("") })
        },
        modifier = modifier.fillMaxWidth(),
    )
}
