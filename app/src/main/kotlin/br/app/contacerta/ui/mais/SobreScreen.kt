package br.app.contacerta.ui.mais

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.components.TelaComTitulo
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TituloSecao
import br.app.contacerta.ui.components.TituloTela

/** Tela "Sobre" (T167): versão, privacidade e bibliotecas de código aberto. */
@Composable
fun SobreScreen(
    versao: String,
    onVoltar: () -> Unit,
) {
    TelaComTitulo(stringResource(R.string.sobre_titulo), onVoltar) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TituloTela(stringResource(R.string.app_name))
            TextoApoio(stringResource(R.string.sobre_versao, versao))
            TextoCorpo(stringResource(R.string.sobre_descricao))
            TituloSecao(stringResource(R.string.sobre_privacidade_titulo))
            TextoCorpo(stringResource(R.string.sobre_privacidade))
            TituloSecao(stringResource(R.string.sobre_bibliotecas_titulo))
            TextoCorpo(stringResource(R.string.sobre_bibliotecas))
        }
    }
}
