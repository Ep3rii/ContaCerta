package br.app.contacerta.ui.contas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.components.BotaoComIcone
import br.app.contacerta.ui.components.BotaoTextoIcone
import br.app.contacerta.ui.components.CabecalhoContas
import br.app.contacerta.ui.components.CartaoContas
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.sincronizacao.CartaoSincronizacao
import br.app.contacerta.ui.theme.Movimento

/**
 * Aba Contas (spec 003): saldo de cada conta, transferência e sincronização. Tocar numa conta abre a lista filtrada (US5-6);
 * num cartão de crédito, as faturas (spec 006).
 */
@Composable
fun ContasScreen(
    acoes: AcoesContas,
    viewModel: ContasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    ContasConteudo(
        estado = estado,
        acoes = acoes,
        onAbrirConta = { id ->
            // O cartão de crédito abre as faturas; as outras contas, os lançamentos delas.
            if (estado.ativas.any { it.conta.id == id && it.faturaAtual != null }) {
                acoes.onFaturas(id)
            } else {
                viewModel.abrirLancamentosDa(id)
                acoes.onAbrirLancamentos()
            }
        },
        onTentarNovamente = viewModel::tentarNovamente,
        onReordenar = viewModel::reordenar,
    ) { CartaoSincronizacao(acoes.onSincronizacao) }
}

/** Conteúdo sem ViewModel (usado também nos screenshots). */
@Composable
fun ContasConteudo(
    estado: ContasUiState,
    acoes: AcoesContas = AcoesContas(),
    onAbrirConta: (Id) -> Unit = {},
    onTentarNovamente: () -> Unit = {},
    onReordenar: (List<Id>) -> Unit = {},
    sincronizacao: @Composable () -> Unit = {},
) {
    var reordenando by rememberSaveable { mutableStateOf(false) }
    when {
        estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
        estado.carregando -> Box(Modifier.fillMaxSize())
        estado.ativas.isEmpty() && estado.arquivadas.isEmpty() ->
            EstadoVazio(
                titulo = stringResource(R.string.contas_vazio_titulo),
                texto = stringResource(R.string.contas_vazio_texto),
                acao = stringResource(R.string.contas_nova),
                onAcao = { acoes.onEditarConta(null) },
            )
        reordenando ->
            ReordenarContas(
                contas = estado.ativas.map { it.conta },
                onConcluir = {
                    reordenando = false
                    onReordenar(it)
                },
                onCancelar = { reordenando = false },
            )
        else -> ListaContas(estado, acoes, onAbrirConta, { reordenando = true }, sincronizacao)
    }
}

@Composable
private fun ListaContas(
    estado: ContasUiState,
    acoes: AcoesContas,
    onAbrirConta: (Id) -> Unit,
    onReordenar: () -> Unit,
    sincronizacao: @Composable () -> Unit,
) {
    var mostrarArquivadas by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { CabecalhoContas(estado) { acoes.onEditarConta(null) } }
        if (estado.ativas.isNotEmpty()) item { CartaoContas(estado.ativas, onAbrirConta, acoes.onEditarConta) }
        if (estado.arquivadas.isNotEmpty()) {
            item {
                BotaoTextoIcone(
                    if (mostrarArquivadas) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    stringResource(R.string.contas_arquivadas, estado.arquivadas.size),
                    { mostrarArquivadas = !mostrarArquivadas },
                    Modifier.testTag(TagsContas.ARQUIVADAS),
                )
            }
            if (mostrarArquivadas) {
                item(key = "arquivadas") {
                    Box(Modifier.animateItem(fadeInSpec = Movimento.medio(), fadeOutSpec = Movimento.curto())) {
                        CartaoContas(estado.arquivadas, onAbrirConta, acoes.onEditarConta)
                    }
                }
            }
        }
        item { BotaoComIcone(R.string.contas_transferir, Icons.Filled.SwapHoriz, TagsContas.TRANSFERIR, acoes.onTransferir) }
        item { BotaoComIcone(R.string.contas_movimento, Icons.Filled.BarChart, TagsContas.MOVIMENTO, acoes.onMovimento) }
        if (estado.ativas.size > 1) {
            item { BotaoComIcone(R.string.contas_reordenar, Icons.Filled.SwapVert, TagsContas.REORDENAR, onReordenar) }
        }
        item { sincronizacao() }
    }
}
