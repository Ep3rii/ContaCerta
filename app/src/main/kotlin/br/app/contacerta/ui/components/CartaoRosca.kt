package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money

/**
 * Rosca com a parte da renda em cada faixa; no centro, quanto da renda foi gasto sem contar o Futuro. A legenda fica ao
 * lado e, com a fonte ampliada, embaixo (FR-037).
 */
@Composable
fun CartaoRosca(
    regra: ResultadoRegra,
    totalDestinado: Money,
    modifier: Modifier = Modifier,
) {
    val foraDaRegra = totalDestinado - Money.sum(regra.faixas.map { it.realizado })
    val partes =
        regra.faixas.map { it.faixa to it.realizado } + listOfNotNull((FaixaRegra.NENHUMA to foraDaRegra).takeIf { foraDaRegra.isPositive })
    Cartao(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.regra_base, valorTexto(regra.receitas)), style = MaterialTheme.typography.bodyMedium)
            if (LocalDensity.current.fontScale > FONTE_AMPLIADA) {
                Rosca(regra, partes, totalDestinado, 160.dp)
                LegendaRegra(partes, regra.receitas, Modifier.fillMaxWidth())
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Rosca(regra, partes, totalDestinado, 124.dp)
                    LegendaRegra(partes, regra.receitas, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Rosca(
    regra: ResultadoRegra,
    partes: List<Pair<FaixaRegra, Money>>,
    totalDestinado: Money,
    diametro: Dp,
) {
    val gasto = totalDestinado - (regra.faixa(FaixaRegra.FUTURO)?.realizado ?: Money.ZERO)
    Box(Modifier.size(diametro), contentAlignment = Alignment.Center) {
        // Gastando mais do que a renda, a volta completa passa a ser o total destinado.
        RoscaRegra(partes.map { it.first.cor() to it.second.cents }, maxOf(regra.receitas.cents, totalDestinado.cents))
        // O anel tem tamanho fixo: o texto do centro amplia só até 130%, para não vazar dele (spec 015).
        val densidade = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(densidade.density, minOf(densidade.fontScale, FONTE_MAXIMA_NO_ANEL))) {
            Column(Modifier.width(diametro * 0.64f), horizontalAlignment = Alignment.CenterHorizontally) {
                LinhaUnica(PercentualBr.formatar(gasto, regra.receitas), MaterialTheme.typography.titleLarge)
                LinhaUnica(
                    stringResource(R.string.regra_renda_gasta),
                    MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                )
            }
        }
    }
}

private const val FONTE_MAXIMA_NO_ANEL = 1.3f
