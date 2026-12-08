package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R

/** Estado de erro com "Tentar novamente". */
@Composable
fun EstadoErro(
    mensagem: String,
    modifier: Modifier = Modifier,
    onTentarNovamente: (() -> Unit)? = null,
) {
    EstadoVazio(
        titulo = mensagem,
        texto = "",
        modifier = modifier,
        acao = onTentarNovamente?.let { stringResource(R.string.tentar_novamente) },
        onAcao = { onTentarNovamente?.invoke() },
    )
}
