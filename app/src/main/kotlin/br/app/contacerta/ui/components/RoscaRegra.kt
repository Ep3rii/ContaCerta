package br.app.contacerta.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke

/** Rosca com uma fatia por cor, em centavos; [total] é a volta completa. */
@Composable
fun RoscaRegra(
    partes: List<Pair<Color, Long>>,
    total: Long,
) {
    val trilho = MaterialTheme.colorScheme.surfaceContainerHighest
    val progresso = progressoDeEntrada(partes)
    Canvas(Modifier.fillMaxSize()) {
        val espessura = size.minDimension * 0.13f
        val traco = Stroke(espessura)
        val canto = Offset(espessura / 2, espessura / 2)
        val area = Size(size.width - espessura, size.height - espessura)
        drawArc(trilho, 0f, 360f, useCenter = false, topLeft = canto, size = area, style = traco)
        var inicio = -90f
        partes.forEach { (cor, valor) ->
            val angulo = 360f * progresso * valor / total.coerceAtLeast(1)
            drawArc(cor, inicio, angulo, useCenter = false, topLeft = canto, size = area, style = traco)
            inicio += angulo
        }
    }
}
