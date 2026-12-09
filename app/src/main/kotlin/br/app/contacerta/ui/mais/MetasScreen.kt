package br.app.contacerta.ui.mais

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.BotaoTexto
import br.app.contacerta.ui.components.CampoFaixaRegra
import br.app.contacerta.ui.components.TelaComTitulo
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TextoErro

/** Tela de metas: o nome de cada faixa e três percentuais que precisam somar 100%. */
@Composable
fun MetasScreen(
    onConcluir: () -> Unit,
    viewModel: MetasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.salvo.collect { onConcluir() } }
    TelaComTitulo(stringResource(R.string.metas_titulo), onConcluir) {
        if (!estado.carregando) {
            MetasConteudo(
                estado,
                viewModel::alterar,
                viewModel::salvar,
                viewModel::restaurarPadrao,
                Modifier,
                viewModel::renomear,
            )
        }
    }
}

/** Formulário de metas sem estado (usado também nos screenshots). */
@Composable
fun MetasConteudo(
    estado: MetasUiState,
    onAlterar: (FaixaRegra, String) -> Unit,
    onSalvar: () -> Unit,
    onPadrao: () -> Unit,
    modifier: Modifier = Modifier,
    onNome: (FaixaRegra, String) -> Unit = { _, _ -> },
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextoCorpo(stringResource(R.string.metas_texto))
        listOf(
            FaixaRegra.NECESSIDADES to estado.necessidades,
            FaixaRegra.DESEJOS to estado.desejos,
            FaixaRegra.FUTURO to estado.futuro,
        ).forEach { (faixa, texto) ->
            CampoFaixaRegra(
                nome = estado.nomes[faixa] ?: stringResource(faixa.rotulo()),
                onNome = { onNome(faixa, it) },
                percentual = texto,
                onPercentual = { onAlterar(faixa, it) },
                tagNome = TagsMetas.nome(faixa),
                tagPercentual = TagsMetas.campo(faixa),
            )
        }
        val soma = Modifier.testTag(TagsMetas.SOMA).semantics { liveRegion = LiveRegionMode.Polite }
        if (estado.valido) {
            TextoCorpo(stringResource(R.string.metas_soma, estado.soma), soma)
        } else {
            TextoErro(stringResource(R.string.metas_erro_soma, estado.soma), soma)
        }
        if (estado.erroGravacao) TextoErro(stringResource(R.string.cadastro_erro_gravacao))
        BotaoPrincipal(stringResource(R.string.salvar), onSalvar, Modifier.testTag(TagsMetas.SALVAR), ativo = estado.valido)
        BotaoTexto(stringResource(R.string.metas_padrao), onPadrao, Modifier.testTag(TagsMetas.PADRAO))
    }
}
