package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResumoConta
import br.app.contacerta.domain.model.Money

/** Entradas, saídas, transferências e resultado de uma conta, ou de todas, no período. */
@Composable
fun CartaoMovimento(
    titulo: String,
    resumo: ResumoConta,
    modifier: Modifier = Modifier,
) {
    Cartao(Modifier.fillMaxWidth()) {
        Column(modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            LinhaValor(stringResource(R.string.contas_entradas), resumo.entradas, EstiloValor.ENTRADA)
            LinhaValor(stringResource(R.string.contas_saidas), resumo.saidas, EstiloValor.SAIDA)
            if (resumo.recebidas != Money.ZERO) {
                LinhaValor(stringResource(R.string.contas_recebidas), resumo.recebidas, EstiloValor.TRANSFERENCIA)
            }
            if (resumo.enviadas != Money.ZERO) {
                LinhaValor(stringResource(R.string.contas_enviadas), resumo.enviadas, EstiloValor.TRANSFERENCIA)
            }
            LinhaValor(stringResource(R.string.contas_resultado), resumo.resultado, EstiloValor.SINAL)
            Text(
                // Em português, o plural "um" do Android inclui o zero: sem este caso, sairia "0 lançamento".
                if (resumo.quantidade == 0) {
                    stringResource(R.string.contas_sem_lancamentos)
                } else {
                    pluralStringResource(R.plurals.contas_lancamentos, resumo.quantidade, resumo.quantidade)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
