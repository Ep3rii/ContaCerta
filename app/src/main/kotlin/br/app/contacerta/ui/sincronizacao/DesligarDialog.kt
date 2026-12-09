package br.app.contacerta.ui.sincronizacao

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.OpcaoDescrita
import br.app.contacerta.ui.components.TextoCorpo

/** Desligar mantendo o arquivo ou apagando-o do serviço, com uma confirmação a mais. Os dados do aparelho sempre ficam. */
@Composable
internal fun DesligarDialog(
    onDesligar: () -> Unit,
    onApagar: () -> Unit,
    onFechar: () -> Unit,
) {
    var apagando by rememberSaveable { mutableStateOf(false) }
    if (apagando) {
        Janela(
            stringResource(R.string.sync_apagar_titulo),
            onFechar,
            AcaoJanela(stringResource(R.string.sync_apagar), {
                onFechar()
                onApagar()
            }, perigo = true),
        ) { TextoCorpo(stringResource(R.string.sync_apagar_texto)) }
        return
    }
    Janela(stringResource(R.string.sync_desligar_titulo), onFechar) {
        TextoCorpo(stringResource(R.string.sync_desligar_texto))
        OpcaoDescrita(stringResource(R.string.sync_desligar_manter), stringResource(R.string.sync_desligar_manter_desc), {
            onFechar()
            onDesligar()
        })
        OpcaoDescrita(
            stringResource(R.string.sync_desligar_apagar),
            stringResource(R.string.sync_desligar_apagar_desc),
            { apagando = true },
            perigo = true,
        )
    }
}
