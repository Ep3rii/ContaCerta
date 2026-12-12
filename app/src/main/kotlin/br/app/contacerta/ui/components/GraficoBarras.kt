package br.app.contacerta.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.GraficoPeriodo
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Com mais barras que isto, só parte delas tem texto embaixo, para os textos não se sobreporem. */
private const val ROTULOS_VISIVEIS = 7

/** Com a fonte acima de 130%, só 4 rótulos cabem inteiros embaixo do gráfico; nenhum fica abaixo de 11sp (spec 017). */
private const val ROTULOS_FONTE_GRANDE = 4
private const val FONTE_GRANDE = 1.3f

/**
 * Barras de receitas × despesas do período (spec 006, regra R2), desenhadas com Canvas. Leitores de tela recebem cada
 * barra com as datas e os dois valores.
 */
@Composable
fun GraficoBarras(
    grafico: GraficoPeriodo,
    modifier: Modifier = Modifier,
) {
    if (grafico.semValores) {
        Text(stringResource(R.string.vg_grafico_sem_valores), modifier = modifier)
        return
    }
    val cores = LocalCoresMarca.current
    val receitasRotulo = stringResource(R.string.vg_receitas)
    val despesasRotulo = stringResource(R.string.vg_despesas)
    val barras = grafico.barras
    val descricao =
        stringResource(R.string.vg_grafico_desc) + " " +
            barras.joinToString("; ") { b ->
                "${b.descricao}: $receitasRotulo ${MoedaBr.formatar(b.receitas)}, $despesasRotulo ${MoedaBr.formatar(b.despesas)}"
            }
    val maximo = barras.maxOf { maxOf(it.receitas.cents, it.despesas.cents) }.coerceAtLeast(1)
    val progresso = progressoDeEntrada(grafico)
    // Com a fonte ampliada, aparecem menos rótulos, cada um com a largura do grupo de barras que ele marca (spec 015).
    val visiveis = if (LocalDensity.current.fontScale > FONTE_GRANDE) ROTULOS_FONTE_GRANDE else ROTULOS_VISIVEIS
    val salto = (barras.size + visiveis - 1) / visiveis
    val linha = MaterialTheme.colorScheme.outlineVariant
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = descricao }) {
        Canvas(Modifier.fillMaxWidth().height(160.dp)) {
            val grupo = size.width / barras.size
            val barra = grupo * 0.32f
            val canto = CornerRadius(3.dp.toPx())
            barras.forEachIndexed { i, b ->
                val x = i * grupo + grupo * 0.15f
                val hR = size.height * progresso * (b.receitas.cents.toFloat() / maximo)
                val hD = size.height * progresso * (b.despesas.cents.toFloat() / maximo)
                drawRoundRect(cores.barraReceitas, Offset(x, size.height - hR), Size(barra, hR), canto)
                drawRoundRect(cores.barraDespesas, Offset(x + barra + grupo * 0.04f, size.height - hD), Size(barra, hD), canto)
            }
            drawLine(linha, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1f)
        }
        Row(Modifier.fillMaxWidth()) {
            barras.indices.chunked(salto).forEach { grupo ->
                Text(
                    barras[grupo.first()].rotulo,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = if (salto == 1) TextAlign.Center else TextAlign.Start,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 11.sp),
                    modifier = Modifier.weight(grupo.size.toFloat()),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Legenda(cores.barraReceitas, receitasRotulo)
            Legenda(cores.barraDespesas, despesasRotulo)
        }
    }
}

@Composable
private fun Legenda(
    cor: Color,
    texto: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(12.dp)) { Canvas(Modifier.size(12.dp)) { drawRoundRect(cor, cornerRadius = CornerRadius(3.dp.toPx())) } }
        Text(texto, style = MaterialTheme.typography.labelMedium)
    }
}
