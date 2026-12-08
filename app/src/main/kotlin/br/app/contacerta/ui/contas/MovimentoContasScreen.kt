package br.app.contacerta.ui.contas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.components.AcoesPeriodo
import br.app.contacerta.ui.components.CabecalhoPeriodo
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.CartaoMovimento
import br.app.contacerta.ui.components.DivisorCartao
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.LinhaNavegacao
import br.app.contacerta.ui.components.TituloSecao

/** Movimento do período por conta (US5-5): consolidado e um cartão por conta; tocar abre a lista filtrada. */
@Composable
fun MovimentoContasScreen(
    onVoltar: () -> Unit,
    onAbrirLancamentos: () -> Unit,
    viewModel: ContasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    MovimentoContasConteudo(
        estado = estado,
        periodo =
            AcoesPeriodo(
                viewModel::escolherMes,
                viewModel::escolherAno,
                viewModel::escolherModo,
                viewModel::mover,
                viewModel::escolherDatas,
            ),
        onVoltar = onVoltar,
        onAbrirConta = { id ->
            viewModel.abrirLancamentosDa(id)
            onAbrirLancamentos()
        },
        onTentarNovamente = viewModel::tentarNovamente,
    )
}

/** Conteúdo sem ViewModel (usado nos screenshots). */
@Composable
fun MovimentoContasConteudo(
    estado: ContasUiState,
    periodo: AcoesPeriodo = AcoesPeriodo(),
    onVoltar: () -> Unit = {},
    onAbrirConta: (Id) -> Unit = {},
    onTentarNovamente: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        CabecalhoPeriodo(stringResource(R.string.contas_movimento_titulo), estado.periodo, estado.anos, periodo, onVoltar)
        when {
            estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
            estado.carregando -> Box(Modifier.fillMaxSize())
            else -> ListaMovimento(estado, onAbrirConta)
        }
    }
}

@Composable
private fun ListaMovimento(
    estado: ContasUiState,
    onAbrirConta: (Id) -> Unit,
) {
    val (paradas, comMovimento) = (estado.ativas + estado.arquivadas).partition { it.resumo.quantidade == 0 }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { CartaoMovimento(stringResource(R.string.contas_consolidado), estado.consolidado) }
        items(comMovimento, key = { it.conta.id }) { item ->
            CartaoMovimento(
                nome(item),
                item.resumo,
                Modifier.clickable(onClickLabel = stringResource(R.string.contas_abrir, item.conta.nome)) { onAbrirConta(item.conta.id) },
            )
        }
        if (paradas.isNotEmpty()) item { ContasParadas(paradas, onAbrirConta) }
    }
}

/** Contas sem lançamentos no período, juntas no fim para não esconder as que têm movimento. */
@Composable
private fun ContasParadas(
    contas: List<ItemConta>,
    onAbrirConta: (Id) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TituloSecao(stringResource(R.string.contas_sem_movimento))
        Cartao(Modifier.fillMaxWidth()) {
            contas.forEachIndexed { i, item ->
                if (i > 0) DivisorCartao()
                LinhaNavegacao(nome(item), { onAbrirConta(item.conta.id) })
            }
        }
    }
}

@Composable
private fun nome(item: ItemConta): String =
    if (item.conta.arquivada) "${item.conta.nome} • ${stringResource(R.string.contas_arquivada)}" else item.conta.nome
