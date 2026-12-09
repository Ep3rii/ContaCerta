package br.app.contacerta.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.ui.components.BotaoContorno
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TextoErro
import br.app.contacerta.ui.components.TituloTela

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel = hiltViewModel()) {
    val processando by viewModel.processando.collectAsStateWithLifecycle()
    val falha by viewModel.falha.collectAsStateWithLifecycle()
    OnboardingConteudo(
        processando = processando,
        falha = falha,
        onListaSugerida = viewModel::usarListaSugerida,
        onVazio = viewModel::comecarVazio,
    )
}

@Composable
fun OnboardingConteudo(
    processando: Boolean,
    falha: Boolean = false,
    onListaSugerida: () -> Unit,
    onVazio: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        TituloTela(stringResource(R.string.onboarding_titulo))
        TextoCorpo(stringResource(R.string.onboarding_texto))
        if (falha) TextoErro(stringResource(R.string.onboarding_erro))
        BotaoPrincipal(
            stringResource(R.string.onboarding_lista_sugerida),
            onListaSugerida,
            ativo = !processando,
            detalhe = stringResource(R.string.onboarding_lista_sugerida_desc),
        )
        BotaoContorno(
            stringResource(R.string.onboarding_vazio),
            onVazio,
            ativo = !processando,
            detalhe = stringResource(R.string.onboarding_vazio_desc),
        )
    }
}
