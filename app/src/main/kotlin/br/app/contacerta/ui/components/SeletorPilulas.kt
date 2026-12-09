package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Escolha de uma entre poucas [opcoes] (valor, rótulo), na mesma faixa segmentada dos modos de período. */
@Composable
fun <T> SeletorPilulas(
    opcoes: List<Pair<T, String>>,
    selecionada: T,
    onSelecionar: (T) -> Unit,
    tag: (T) -> String,
    modifier: Modifier = Modifier,
) {
    FaixaSegmentada(opcoes, selecionada, onSelecionar, tag, modifier)
}
