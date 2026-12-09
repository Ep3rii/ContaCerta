package br.app.contacerta.seguranca

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.EstadoDestaque

/** Identificador do botão de desbloqueio para testes de UI. */
const val TAG_DESBLOQUEAR = "bloqueio_desbloquear"

/** Tela exibida no lugar do app enquanto ele está bloqueado; nenhum dado financeiro aparece. */
@Composable
fun TelaBloqueio(onDesbloquear: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        EstadoDestaque(Icons.Filled.Lock, stringResource(R.string.bloqueio_titulo), texto = stringResource(R.string.bloqueio_texto)) {
            BotaoPrincipal(stringResource(R.string.bloqueio_desbloquear), onDesbloquear, Modifier.testTag(TAG_DESBLOQUEAR))
        }
    }
}
