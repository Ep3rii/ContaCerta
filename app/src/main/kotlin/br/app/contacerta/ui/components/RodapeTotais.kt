package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.ui.lancamentos.ListaUiState
import br.app.contacerta.ui.lancamentos.TagsLista

/** Rodapé com quantidade e totais do filtro, sem transferências (US3-3). */
@Composable
fun RodapeTotais(estado: ListaUiState) {
    val t = estado.totais
    Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth().testTag(TagsLista.RODAPE)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(pluralStringResource(R.plurals.encontrados, t.quantidade, t.quantidade), style = MaterialTheme.typography.labelLarge)
            Text(
                stringResource(R.string.rodape_entradas, MoedaBr.formatar(t.entradas)) + "  •  " +
                    stringResource(R.string.rodape_saidas, MoedaBr.formatar(t.saidas)),
                style = MaterialTheme.typography.bodySmall,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.rodape_saldo), style = MaterialTheme.typography.bodySmall)
                ValorMonetario(t.saldo, estilo = EstiloValor.SINAL, textStyle = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
