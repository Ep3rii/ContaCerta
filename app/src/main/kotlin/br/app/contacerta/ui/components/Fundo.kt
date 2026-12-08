package br.app.contacerta.ui.components

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Fundo do app na cor do tema; também cobre o que está por baixo. */
@Composable
fun Fundo(
    modifier: Modifier = Modifier,
    conteudo: @Composable () -> Unit,
) {
    Surface(modifier) { conteudo() }
}
