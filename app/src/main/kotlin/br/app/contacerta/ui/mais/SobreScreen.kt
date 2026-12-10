package br.app.contacerta.ui.mais

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.CartaoBoasVindas
import br.app.contacerta.ui.components.TelaComTitulo
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TituloSecao

/** Tela "Sobre" (T167): versão, privacidade e bibliotecas de código aberto. */
@Composable
fun SobreScreen(
    versao: String,
    onVoltar: () -> Unit,
) {
    TelaComTitulo(stringResource(R.string.sobre_titulo), onVoltar) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // O mesmo cartão da marca da primeira abertura, com a versão no texto.
            CartaoBoasVindas(
                stringResource(R.string.app_name),
                stringResource(R.string.sobre_versao, versao) + " · " + stringResource(R.string.sobre_descricao),
                listOf(
                    Icons.Filled.Lock to stringResource(R.string.onboarding_ponto_aparelho),
                    Icons.Filled.WifiOff to stringResource(R.string.onboarding_ponto_internet),
                    Icons.Filled.CloudSync to stringResource(R.string.onboarding_ponto_nuvem),
                ),
            )
            Secao(stringResource(R.string.sobre_privacidade_titulo), stringResource(R.string.sobre_privacidade))
            Secao(stringResource(R.string.sobre_licenca_titulo), stringResource(R.string.sobre_licenca))
            Secao(stringResource(R.string.sobre_bibliotecas_titulo), stringResource(R.string.sobre_bibliotecas))
        }
    }
}

@Composable
private fun Secao(
    titulo: String,
    texto: String,
) {
    TituloSecao(titulo)
    Cartao(Modifier.fillMaxWidth()) { TextoCorpo(texto, Modifier.padding(16.dp)) }
}
