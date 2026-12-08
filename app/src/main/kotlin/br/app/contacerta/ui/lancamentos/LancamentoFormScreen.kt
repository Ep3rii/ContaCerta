package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.components.CampoValorDestaque
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.SeletorFaixaRegra

/** Formulário de lançamento (FR-001). [onConcluir] recebe a mensagem de confirmação. */
@Composable
fun LancamentoFormScreen(
    onConcluir: (String?) -> Unit,
    viewModel: LancamentoFormViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalResources.current
    val ciclo = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, ciclo) {
        // Só consome o "Salvo" com a tela em primeiro plano: fora dele, o evento espera em vez de se perder.
        ciclo.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.eventos.collect { if (it is EventoForm.Salvo) onConcluir(contexto.getString(R.string.salvo)) }
        }
    }
    LancamentoFormConteudo(
        estado = estado,
        acoes =
            AcoesForm(
                onTipo = viewModel::onTipo,
                onData = viewModel::onData,
                onConta = viewModel::onConta,
                onContaDestino = viewModel::onContaDestino,
                onDescricao = viewModel::onDescricao,
                onCategoria = viewModel::onCategoria,
                onSubcategoria = viewModel::onSubcategoria,
                onFaixa = viewModel::onFaixa,
                onValor = viewModel::onValor,
                onObservacao = viewModel::onObservacao,
                onRepetir = viewModel::onRepetir,
                onSalvar = viewModel::salvar,
                onVoltar = { onConcluir(null) },
            ),
    )
}

/** Formulário sem ViewModel (usado nos screenshots). "Salvar" fica fixo embaixo, acima do teclado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LancamentoFormConteudo(
    estado: FormUiState,
    acoes: AcoesForm,
) {
    val disponivel = !estado.carregando && estado.indisponivel == null
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.editando) R.string.form_titulo_editar else R.string.form_titulo_nova)) },
                navigationIcon = {
                    IconButton(onClick = acoes.onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
            )
        },
        bottomBar = { if (disponivel) BotaoSalvar(estado, acoes.onSalvar) },
    ) { padding ->
        estado.indisponivel?.let {
            EstadoVazio(
                titulo =
                    stringResource(
                        if (it ==
                            Indisponivel.VARIOS_VALORES
                        ) {
                            R.string.erro_varios_valores
                        } else {
                            R.string.erro_nao_encontrado
                        },
                    ),
                texto = "",
                modifier = Modifier.padding(padding),
            )
        }
        if (!disponivel) return@Scaffold
        val f = estado.form
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SeletorTipoLancamento(f.tipo, acoes.onTipo)
            CampoValorDestaque(
                texto = f.valorTexto,
                onTextoChange = acoes.onValor,
                rotulo = stringResource(R.string.campo_valor),
                erro = estado.erro(CampoLancamento.VALOR),
                cor = corTipo(f.tipo),
                modifier = Modifier.testTag(TagsFormulario.VALOR),
            )
            Cartao(Modifier.fillMaxWidth()) { LinhasLancamento(estado, acoes) }
            if (f.tipo == TipoLancamento.SAIDA) {
                SeletorFaixaRegra(
                    estado.faixa,
                    estado.erro(CampoLancamento.GRUPO),
                    mostrar = estado.erros.keys == setOf(CampoLancamento.GRUPO),
                    onFaixa = acoes.onFaixa,
                    tag = TagsFormulario::faixa,
                )
            }
            Text(
                stringResource(R.string.form_salvo_no_aparelho),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun BotaoSalvar(
    estado: FormUiState,
    onSalvar: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        if (estado.falhaGravacao) {
            Text(
                stringResource(R.string.erro_gravacao),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
        Button(
            onClick = onSalvar,
            enabled = !estado.salvando,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(TagsFormulario.SALVAR),
        ) {
            val texto =
                when (estado.form.tipo) {
                    TipoLancamento.ENTRADA -> R.string.form_salvar_entrada
                    TipoLancamento.TRANSFERENCIA -> R.string.form_salvar_transferencia
                    else -> R.string.form_salvar_saida
                }
            Text(stringResource(texto))
        }
    }
}
