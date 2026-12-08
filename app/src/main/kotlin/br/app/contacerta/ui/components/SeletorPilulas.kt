package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Pílulas de mesma largura para escolher uma entre poucas [opcoes] (valor, rótulo). */
@Composable
fun <T> SeletorPilulas(
    opcoes: List<Pair<T, String>>,
    selecionada: T,
    onSelecionar: (T) -> Unit,
    tag: (T) -> String,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opcoes.forEach { (valor, rotulo) ->
            Pilula(rotulo, valor == selecionada, { onSelecionar(valor) }, Modifier.weight(1f).testTag(tag(valor)))
        }
    }
}
