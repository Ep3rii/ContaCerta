package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.filter.TotaisFiltro

/** Topo da lista de um banco: entradas, saídas e o resultado do período, no visual dos Relatórios. */
@Composable
fun ResumoDaConta(t: TotaisFiltro) {
    val resultado = stringResource(if (t.saldo.isNegative) R.string.vg_faltou else R.string.vg_sobrou)
    val cartoes: List<@Composable (Modifier) -> Unit> =
        listOf(
            { m -> CartaoTotal(stringResource(R.string.conta_entradas), t.entradas, EstiloValor.ENTRADA, m) },
            { m -> CartaoTotal(stringResource(R.string.conta_saidas), t.saidas, EstiloValor.SAIDA, m) },
            { m -> CartaoTotal(resultado, t.saldo, EstiloValor.SINAL, m, destaque = true) },
        )
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (LocalDensity.current.fontScale > FONTE_EMPILHAR) {
            cartoes.forEach { it(Modifier.fillMaxWidth()) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { cartoes.forEach { it(Modifier.weight(1f)) } }
        }
        Text(pluralStringResource(R.plurals.contas_lancamentos, t.quantidade, t.quantidade), style = MaterialTheme.typography.bodySmall)
    }
}
