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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.GraficoAno
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.ui.theme.LocalCoresFinanceiras

private val MESES_CURTOS = listOf("Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez")

/**
 * Barras de receitas × despesas de janeiro a dezembro (FR-009, regra R2), desenhadas com Canvas
 * (research R10). Leitores de tela recebem a lista de meses com os dois valores.
 */
@Composable
fun GraficoBarrasMensal(
    grafico: GraficoAno,
    modifier: Modifier = Modifier,
) {
    if (grafico.meses.all { it.receitas.isZero && it.despesas.isZero }) {
        // US2-5: nada de gráfico em branco — explica que o ano não tem receitas nem despesas.
        Text(stringResource(R.string.vg_grafico_sem_valores, grafico.ano), modifier = modifier)
        return
    }
    val cores = LocalCoresFinanceiras.current
    val receitasRotulo = stringResource(R.string.vg_receitas)
    val despesasRotulo = stringResource(R.string.vg_despesas)
    val descricao =
        stringResource(R.string.vg_grafico_mensal_desc, grafico.ano) + " " +
            grafico.meses.joinToString("; ") { m ->
                "${Periodo.MESES[m.mes - 1]}: $receitasRotulo ${MoedaBr.formatar(m.receitas)}, " +
                    "$despesasRotulo ${MoedaBr.formatar(m.despesas)}"
            }
    val maximo = grafico.meses.maxOf { maxOf(it.receitas.cents, it.despesas.cents) }.coerceAtLeast(1)
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = descricao }) {
        Canvas(Modifier.fillMaxWidth().height(160.dp)) {
            val grupo = size.width / grafico.meses.size
            val barra = grupo * 0.32f
            grafico.meses.forEachIndexed { i, m ->
                val x = i * grupo + grupo * 0.15f
                val hR = size.height * (m.receitas.cents.toFloat() / maximo)
                val hD = size.height * (m.despesas.cents.toFloat() / maximo)
                drawRect(cores.entrada, Offset(x, size.height - hR), Size(barra, hR))
                drawRect(cores.saida, Offset(x + barra + grupo * 0.04f, size.height - hD), Size(barra, hD))
            }
            drawLine(Color.Gray, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1f)
        }
        Row(Modifier.fillMaxWidth()) {
            MESES_CURTOS.forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 11.sp),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Legenda(cores.entrada, receitasRotulo)
            Legenda(cores.saida, despesasRotulo)
        }
    }
}

@Composable
internal fun Legenda(
    cor: Color,
    texto: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(12.dp)) { Canvas(Modifier.size(12.dp)) { drawRect(cor) } }
        Text(texto, style = MaterialTheme.typography.labelMedium)
    }
}
