package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import br.app.contacerta.R

/** Linha que abre um menu de opções. [opcoes] são pares (id, nome); cada opção tem a tag `"$tag:$id"`. */
@Composable
fun LinhaSelecao(
    rotulo: String,
    opcoes: List<Pair<String, String>>,
    selecionado: String?,
    erro: String?,
    onSelecionar: (String) -> Unit,
    tag: String,
) {
    var aberto by remember { mutableStateOf(false) }
    Box {
        val nome = opcoes.firstOrNull { it.first == selecionado }?.second ?: stringResource(R.string.form_escolher)
        LinhaClicavel(rotulo, nome, erro, Role.DropdownList, Modifier.testTag(tag)) { aberto = true }
        Box(Modifier.align(Alignment.BottomEnd)) {
            DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
                opcoes.forEach { (id, opcao) ->
                    DropdownMenuItem(
                        text = { Text(opcao) },
                        onClick = {
                            aberto = false
                            onSelecionar(id)
                        },
                        modifier = Modifier.testTag("$tag:$id"),
                    )
                }
            }
        }
    }
}
