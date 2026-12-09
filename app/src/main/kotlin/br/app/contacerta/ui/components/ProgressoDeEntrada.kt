package br.app.contacerta.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import br.app.contacerta.ui.theme.Movimento

/** Vai de 0 a 1 quando a peça aparece e de novo quando [chave] muda: gráficos e barras crescem até o valor. */
@Composable
internal fun progressoDeEntrada(chave: Any?): Float {
    val progresso = remember { Animatable(0f) }
    LaunchedEffect(chave) {
        progresso.snapTo(0f)
        progresso.animateTo(1f, Movimento.medio())
    }
    return progresso.value
}
