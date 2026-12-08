package br.app.contacerta.ui.mais

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.ui.cadastros.rotulo

/** Tela de metas: três percentuais que precisam somar 100%. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetasScreen(
    onConcluir: () -> Unit,
    viewModel: MetasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.salvo.collect { onConcluir() } }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.metas_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onConcluir) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
            )
        },
    ) { padding ->
        if (!estado.carregando) {
            MetasConteudo(
                estado,
                viewModel::alterar,
                viewModel::salvar,
                viewModel::restaurarPadrao,
                Modifier.padding(padding),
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
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.metas_texto), style = MaterialTheme.typography.bodyMedium)
        listOf(
            FaixaRegra.NECESSIDADES to estado.necessidades,
            FaixaRegra.DESEJOS to estado.desejos,
            FaixaRegra.FUTURO to estado.futuro,
        ).forEach { (faixa, texto) ->
            OutlinedTextField(
                value = texto,
                onValueChange = { onAlterar(faixa, it) },
                label = { Text(stringResource(faixa.rotulo())) },
                suffix = { Text("%") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag(TagsMetas.campo(faixa)),
            )
        }
        val textoSoma =
            if (estado.valido) stringResource(R.string.metas_soma, estado.soma) else stringResource(R.string.metas_erro_soma, estado.soma)
        Text(
            textoSoma,
            color = if (estado.valido) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag(TagsMetas.SOMA).semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (estado.erroGravacao) Text(stringResource(R.string.cadastro_erro_gravacao), color = MaterialTheme.colorScheme.error)
        Button(onClick = onSalvar, enabled = estado.valido, modifier = Modifier.fillMaxWidth().testTag(TagsMetas.SALVAR)) {
            Text(stringResource(R.string.salvar))
        }
        TextButton(onClick = onPadrao, modifier = Modifier.testTag(TagsMetas.PADRAO)) { Text(stringResource(R.string.metas_padrao)) }
    }
}
