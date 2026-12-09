package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import br.app.contacerta.R

/** Linha de formulário que abre o [PainelEscolha]. [opcoes] são pares (id, nome); cada opção tem a tag `"$tag:$id"`. */
@Composable
fun LinhaSelecao(
    rotulo: String,
    opcoes: List<Pair<String, String>>,
    selecionado: String?,
    erro: String?,
    onSelecionar: (String) -> Unit,
    tag: String,
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    val nome = opcoes.firstOrNull { it.first == selecionado }?.second ?: stringResource(R.string.form_escolher)
    LinhaClicavel(rotulo, nome, erro, Role.DropdownList, Modifier.testTag(tag)) { aberto = true }
    if (aberto) PainelEscolha(rotulo, opcoes, selecionado, onSelecionar, { aberto = false }, tag)
}
