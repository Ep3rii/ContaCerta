package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Resumo

/** Receitas, despesas e o que sobrou; embaixo, transferências e quantidade de lançamentos. */
@Composable
internal fun TotaisDoPeriodo(r: Resumo) {
    val resultado = stringResource(if (r.resultado.isNegative) R.string.vg_faltou else R.string.vg_sobrou)
    val cartoes: List<@Composable (Modifier) -> Unit> =
        listOf(
            { m -> CartaoTotal(stringResource(R.string.vg_receitas), r.receitas, EstiloValor.ENTRADA, m) },
            { m -> CartaoTotal(stringResource(R.string.vg_despesas), r.despesas, EstiloValor.SAIDA, m) },
            // US2-1: verde se ≥ 0, vermelho se < 0.
            { m -> CartaoTotal(resultado, r.resultado, EstiloValor.SINAL, m, destaque = true) },
        )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Com a fonte ampliada (FR-037), um embaixo do outro: lado a lado os valores ficariam minúsculos.
        if (LocalDensity.current.fontScale > FONTE_EMPILHAR) {
            cartoes.forEach { it(Modifier.fillMaxWidth()) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { cartoes.forEach { it(Modifier.weight(1f)) } }
        }
        val estilo = MaterialTheme.typography.bodySmall
        // Sem transferências no período, a linha some em vez de mostrar R$ 0,00.
        if (!r.transferido.isZero) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.vg_transferido), style = estilo)
                ValorMonetario(r.transferido, estilo = EstiloValor.TRANSFERENCIA, textStyle = estilo)
            }
        }
        Text(pluralStringResource(R.plurals.contas_lancamentos, r.quantidade, r.quantidade), style = estilo)
    }
}
