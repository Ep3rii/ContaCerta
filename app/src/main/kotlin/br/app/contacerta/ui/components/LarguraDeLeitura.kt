package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Largura máxima do conteúdo: em tablet ou celular deitado, as telas não esticam de ponta a ponta. */
val LARGURA_MAXIMA: Dp = 720.dp

/** Altura abaixo da qual a tela é baixa (celular deitado): cabeçalhos longos passam a rolar com a lista. */
val ALTURA_BAIXA: Dp = 480.dp

/** Centraliza o [conteudo] e limita a largura a [LARGURA_MAXIMA]; em celulares em pé, não muda nada. */
@Composable
fun LarguraDeLeitura(conteudo: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = LARGURA_MAXIMA).fillMaxSize()) { conteudo() }
    }
}
