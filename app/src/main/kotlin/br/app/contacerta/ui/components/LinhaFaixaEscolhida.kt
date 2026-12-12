package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R

/**
 * Faixa da regra já definida pela categoria, numa linha só (spec 017, P1): o formulário não mostra as quatro opções
 * quando não há o que escolher. "Mudar" abre as opções para esta saída.
 */
@Composable
fun LinhaFaixaEscolhida(
    nome: String,
    onMudar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Cartao(modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.form_regra),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(nome, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag(TAG_FAIXA_ESCOLHIDA))
            }
            TextButton(onClick = onMudar) { Text(stringResource(R.string.form_regra_mudar)) }
        }
    }
}

/** Etiqueta do nome da faixa, para os testes. */
const val TAG_FAIXA_ESCOLHIDA = "form_faixa_escolhida"
