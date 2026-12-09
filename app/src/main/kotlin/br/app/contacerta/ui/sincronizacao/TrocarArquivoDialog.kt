package br.app.contacerta.ui.sincronizacao

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.OpcaoDescrita
import br.app.contacerta.ui.components.TextoCorpo

/** Trocar para um arquivo novo ou para um que já existe. O anterior continua no serviço. */
@Composable
internal fun TrocarArquivoDialog(
    onCriar: () -> Unit,
    onJaTenho: () -> Unit,
    onFechar: () -> Unit,
) {
    Janela(stringResource(R.string.sync_trocar_arquivo), onFechar) {
        TextoCorpo(stringResource(R.string.sync_trocar_texto))
        OpcaoDescrita(stringResource(R.string.sync_criar_outro), stringResource(R.string.sync_criar_outro_desc), onCriar)
        OpcaoDescrita(stringResource(R.string.sync_ja_tenho), stringResource(R.string.sync_ja_tenho_desc), onJaTenho)
    }
}
