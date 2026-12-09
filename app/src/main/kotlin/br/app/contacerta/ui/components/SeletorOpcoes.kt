package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/**
 * Campo de seleção que abre o [PainelEscolha]. [opcoes] são pares (valor, rótulo); [tag] identifica o campo e cada opção
 * (`"$tag:$valor"`) em testes de UI.
 */
@Composable
fun <T> SeletorOpcoes(
    rotulo: String,
    opcoes: List<Pair<T, String>>,
    selecionado: T,
    onSelecionar: (T) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    CampoEscolha(rotulo, opcoes.firstOrNull { it.first == selecionado }?.second.orEmpty(), { aberto = true }, modifier.testTag(tag))
    if (aberto) PainelEscolha(rotulo, opcoes, selecionado, onSelecionar, { aberto = false }, tag)
}
