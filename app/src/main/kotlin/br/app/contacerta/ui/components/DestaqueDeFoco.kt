package br.app.contacerta.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

/**
 * Linha embaixo do campo que está recebendo o texto (spec 017, P1): mostra onde se está digitando, com contraste de
 * pelo menos 3:1 (WCAG 1.4.11). Os campos das linhas de formulário não têm caixa própria.
 */
@Composable
fun Modifier.destaqueDeFoco(focado: Boolean): Modifier {
    if (!focado) return this
    val cor = MaterialTheme.colorScheme.primary
    return drawBehind {
        val espessura = 2.dp.toPx()
        val y = size.height - espessura / 2
        drawLine(cor, Offset(0f, y), Offset(size.width, y), strokeWidth = espessura)
    }
}
