package br.app.contacerta.ui.categorias

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.LinhaUnica
import br.app.contacerta.ui.components.cor

/** Tudo o que vem antes da lista de categorias. */
@Composable
internal fun ResumoRegra(
    estado: CategoriasUiState,
    acoes: AcoesRegra,
) {
    val regra = estado.regra
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (regra.semReceitas) {
            Cartao(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.regra_sem_receitas), Modifier.padding(16.dp).testTag(TagsCategorias.SEM_RECEITAS))
            }
        } else {
            CartaoRosca(regra, regra.totalDestinado(estado.totalDespesas))
            val escala = escalaBarras(regra)
            regra.faixas.forEach { CartaoFaixa(it, regra, escala) }
            regra.faixa(FaixaRegra.FUTURO)?.let(regra::diferenca)?.takeIf { it.isPositive }?.let { CartaoFuturo(it, acoes.onGuardar) }
        }
        OutlinedButton(onClick = acoes.onAjustarMetas, modifier = Modifier.fillMaxWidth().testTag(TagsCategorias.AJUSTAR_METAS)) {
            Text(stringResource(R.string.regra_ajustar_metas))
        }
        AlertasRegra(estado.alertas)
        Text(
            stringResource(R.string.categorias_despesas),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (estado.despesas.isEmpty()) Text(stringResource(R.string.categorias_sem_despesas), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Rosca com a parte da renda em cada faixa; no centro, quanto da renda foi gasto sem contar o Futuro. */
@Composable
private fun CartaoRosca(
    regra: ResultadoRegra,
    totalDestinado: Money,
) {
    val foraDaRegra = totalDestinado - Money.sum(regra.faixas.map { it.realizado })
    val partes =
        regra.faixas.map { it.faixa to it.realizado } + listOfNotNull((FaixaRegra.NENHUMA to foraDaRegra).takeIf { foraDaRegra.isPositive })
    val gasto = totalDestinado - (regra.faixa(FaixaRegra.FUTURO)?.realizado ?: Money.ZERO)
    Cartao(Modifier.fillMaxWidth().testTag(TagsCategorias.REGRA)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.regra_base, valorTexto(regra.receitas)), style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                    // Gastando mais do que a renda, a volta completa passa a ser o total destinado.
                    RoscaRegra(partes.map { it.first.cor() to it.second.cents }, maxOf(regra.receitas.cents, totalDestinado.cents))
                    Column(Modifier.width(88.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        LinhaUnica(PercentualBr.formatar(gasto, regra.receitas), MaterialTheme.typography.titleLarge)
                        LinhaUnica(
                            stringResource(R.string.regra_renda_gasta),
                            MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                        )
                    }
                }
                Column(Modifier.width(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    partes.forEach { (faixa, valor) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(10.dp).background(faixa.cor(), CircleShape))
                            Text(
                                stringResource(faixa.rotulo()),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(PercentualBr.formatar(valor, regra.receitas), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoscaRegra(
    partes: List<Pair<Color, Long>>,
    total: Long,
) {
    val trilho = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(Modifier.fillMaxSize()) {
        val espessura = size.minDimension * 0.13f
        val traco = Stroke(espessura)
        val canto = Offset(espessura / 2, espessura / 2)
        val area = Size(size.width - espessura, size.height - espessura)
        drawArc(trilho, 0f, 360f, useCenter = false, topLeft = canto, size = area, style = traco)
        var inicio = -90f
        partes.forEach { (cor, valor) ->
            val angulo = 360f * valor / total.coerceAtLeast(1)
            drawArc(cor, inicio, angulo, useCenter = false, topLeft = canto, size = area, style = traco)
            inicio += angulo
        }
    }
}
