package br.app.contacerta.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Barra da faixa com um traço vertical na posição da meta. */
@Composable
fun BarraComMeta(
    fracao: Float,
    meta: Float,
    cor: Color,
) {
    val trilho = MaterialTheme.colorScheme.surfaceContainerHighest
    val progresso = progressoDeEntrada(fracao)
    val marca = MaterialTheme.colorScheme.onSurface
    val fundo = MaterialTheme.colorScheme.surfaceContainerLowest
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val altura = 8.dp.toPx()
        val topo = (size.height - altura) / 2
        val canto = CornerRadius(altura / 2)
        drawRoundRect(trilho, Offset(0f, topo), Size(size.width, altura), canto)
        drawRoundRect(cor, Offset(0f, topo), Size(size.width * fracao.coerceIn(0f, 1f) * progresso, altura), canto)
        // O contorno na cor do cartão destaca o traço mesmo sobre uma barra escura.
        val x = size.width * meta.coerceIn(0f, 1f)
        drawRect(fundo, Offset(x - 3.dp.toPx(), topo), Size(6.dp.toPx(), altura))
        drawRect(marca, Offset(x - 1.dp.toPx(), 0f), Size(2.dp.toPx(), size.height))
    }
}
