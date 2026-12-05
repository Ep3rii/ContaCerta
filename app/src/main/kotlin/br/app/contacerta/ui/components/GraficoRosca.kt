package br.app.contacerta.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.RankingCategorias
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.format.PercentualBr

/** Paleta das fatias, distinguível nos temas claro e escuro. */
val CoresCategorias =
    listOf(
        Color(0xFF10B981),
        Color(0xFF3B82F6),
        Color(0xFFF59E0B),
        Color(0xFFEC4899),
        Color(0xFF8B5CF6),
        Color(0xFF06B6D4),
        Color(0xFFF97316),
        Color(0xFF94A3B8),
    )

/**
 * Rosca das despesas por categoria (FR-009, regra R3): 7 maiores + "Outras", com legenda de percentual e
 * valor. A legenda também é a descrição acessível do gráfico.
 */
@Composable
fun GraficoRosca(
    fatias: List<TotalCategoria>,
    modifier: Modifier = Modifier,
) {
    val total = RankingCategorias.total(fatias)
    val descricao =
        stringResource(R.string.vg_rosca_desc) + " " +
            fatias.joinToString("; ") { "${it.nome}: ${PercentualBr.formatar(it.valor, total)}, ${MoedaBr.formatar(it.valor)}" }
    Column(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = descricao },
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(150.dp)) {
            val espessura = size.minDimension * 0.18f
            var inicio = -90f
            fatias.forEachIndexed { i, f ->
                val angulo = 360f * f.valor.cents / total.cents.coerceAtLeast(1)
                drawArc(
                    color = CoresCategorias[i % CoresCategorias.size],
                    startAngle = inicio,
                    sweepAngle = angulo,
                    useCenter = false,
                    topLeft = Offset(espessura / 2, espessura / 2),
                    size = Size(size.width - espessura, size.height - espessura),
                    style = Stroke(width = espessura),
                )
                inicio += angulo
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            fatias.forEachIndexed { i, f ->
                // Nome numa linha e percentual • valor na seguinte: com fonte ampliada nenhum dos dois some.
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.padding(top = 4.dp).size(12.dp)) {
                        Canvas(Modifier.size(12.dp)) { drawRect(CoresCategorias[i % CoresCategorias.size]) }
                    }
                    Column {
                        Text(f.nome, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${PercentualBr.formatar(f.valor, total)} • ${MoedaBr.formatar(f.valor)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}
