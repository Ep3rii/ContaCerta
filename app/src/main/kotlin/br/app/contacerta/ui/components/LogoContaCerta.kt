package br.app.contacerta.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Logo do ContaCerta: um "C" com o sinal de conferido. */
@Composable
internal fun LogoContaCerta(modifier: Modifier) {
    val cores = LocalCoresMarca.current
    Canvas(modifier) {
        val u = size.width / LADO_LOGO

        fun ponto(
            x: Float,
            y: Float,
        ): Offset = Offset((x - MARGEM_LOGO) * u, (y - MARGEM_LOGO) * u)
        val traco = Stroke(13 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawArc(cores.logoLetra, -58f, -244f, useCenter = false, topLeft = ponto(18f, 19f), size = Size(62 * u, 62 * u), style = traco)
        val sinal =
            Path().apply {
                ponto(47f, 50f).let { moveTo(it.x, it.y) }
                ponto(58f, 61f).let { lineTo(it.x, it.y) }
                ponto(84f, 35f).let { lineTo(it.x, it.y) }
            }
        drawPath(sinal, cores.logoSinal, style = traco)
    }
}

// A logo foi desenhada numa área de 82 unidades, a partir de (9, 9).
private const val LADO_LOGO = 82f

private const val MARGEM_LOGO = 9f
