package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/**
 * Campo de seleção (somente leitura) com menu de opções. [opcoes] são pares (valor, rótulo); [tag]
 * identifica o campo e cada opção (`"$tag:$valor"`) em testes de UI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SeletorOpcoes(
    rotulo: String,
    opcoes: List<Pair<T, String>>,
    selecionado: T,
    onSelecionar: (T) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    var aberto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = aberto, onExpandedChange = { aberto = it }, modifier = modifier) {
        OutlinedTextField(
            value = opcoes.firstOrNull { it.first == selecionado }?.second.orEmpty(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(rotulo) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = aberto) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).testTag(tag),
        )
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }, modifier = Modifier.exposedDropdownSize()) {
            opcoes.forEach { (valor, nome) ->
                DropdownMenuItem(
                    text = { Text(nome) },
                    onClick = {
                        aberto = false
                        onSelecionar(valor)
                    },
                    modifier = Modifier.testTag("$tag:$valor"),
                )
            }
        }
    }
}
