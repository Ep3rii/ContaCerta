package br.app.contacerta.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import br.app.contacerta.ui.theme.Movimento

/** Encolhe um pouco enquanto a peça está pressionada, para o toque ser sentido. */
@Composable
internal fun Modifier.escalaAoTocar(interacao: MutableInteractionSource): Modifier {
    val pressionado by interacao.collectIsPressedAsState()
    val escala by animateFloatAsState(if (pressionado) ESCALA_PRESSIONADO else 1f, Movimento.curto(), label = "toque")
    return graphicsLayer {
        scaleX = escala
        scaleY = escala
    }
}

private const val ESCALA_PRESSIONADO = 0.97f
