package br.app.contacerta.seguranca

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.app.contacerta.R

/** Identificador do botão de desbloqueio para testes de UI. */
const val TAG_DESBLOQUEAR = "bloqueio_desbloquear"

/** Tela exibida no lugar do app enquanto ele está bloqueado; nenhum dado financeiro aparece. */
@Composable
fun TelaBloqueio(onDesbloquear: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.bloqueio_titulo), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(stringResource(R.string.bloqueio_texto), textAlign = TextAlign.Center)
        Button(onClick = onDesbloquear, modifier = Modifier.testTag(TAG_DESBLOQUEAR)) {
            Text(stringResource(R.string.bloqueio_desbloquear))
        }
    }
}
