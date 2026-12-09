package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** Barra horizontal com a [fracao] (0 a 1) preenchida. É decorativa: o valor deve aparecer em texto ao lado. */
@Composable
fun BarraProporcao(
    fracao: Float,
    cor: Color,
) {
    val progresso = progressoDeEntrada(fracao)
    LinearProgressIndicator(
        progress = { fracao.coerceIn(0f, 1f) * progresso },
        color = cor,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        gapSize = 0.dp,
        drawStopIndicator = {},
        modifier = Modifier.fillMaxWidth().height(6.dp).clearAndSetSemantics {},
    )
}
