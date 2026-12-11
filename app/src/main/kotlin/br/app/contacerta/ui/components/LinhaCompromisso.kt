package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.relatorio.CompromissoDoMes

/** Um mês futuro com o que já está previsto para pagar e para receber (spec 014, US3). */
@Composable
fun LinhaCompromisso(c: CompromissoDoMes) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(nomeCurto(c.mes), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            if (c.aPagar.isZero && c.aReceber.isZero) {
                Text(
                    stringResource(R.string.compromissos_nada),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                )
            }
            if (!c.aPagar.isZero) ValorMonetario(c.aPagar, estilo = EstiloValor.SAIDA, prefixo = "−", umaLinha = true)
            if (!c.aReceber.isZero) ValorMonetario(c.aReceber, estilo = EstiloValor.ENTRADA, prefixo = "+", umaLinha = true)
        }
    }
}
