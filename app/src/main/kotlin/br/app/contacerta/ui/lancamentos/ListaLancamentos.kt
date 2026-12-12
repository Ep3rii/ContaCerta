package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import br.app.contacerta.R
import br.app.contacerta.domain.filter.CampoOrdenacao
import br.app.contacerta.ui.components.CabecalhoDia
import br.app.contacerta.ui.components.DivisorCartao
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.LinhaLancamento
import br.app.contacerta.ui.theme.Movimento

/** Conteúdo sem estado da lista (usado também nos testes de screenshot). */
@Composable
fun LancamentosConteudo(
    estado: ListaUiState,
    linhas: LazyPagingItems<LinhaLista>,
    onNovo: () -> Unit,
    onEditar: (String) -> Unit,
    onDuplicar: (String) -> Unit,
    onExcluir: (ItemLancamento) -> Unit,
    onLimparFiltros: () -> Unit = {},
    onTentarNovamente: () -> Unit = {},
    topo: (@Composable () -> Unit)? = null,
) {
    val carregandoPagina = linhas.loadState.refresh is LoadState.Loading
    val semLinhas = estado.erro || linhas.loadState.refresh is LoadState.Error || estado.carregando || linhas.itemCount == 0
    if (topo == null && semLinhas) {
        SemLinhas(estado, linhas, carregandoPagina, onNovo, onLimparFiltros, onTentarNovamente)
        return
    }
    // Tela baixa (celular deitado): o [topo] rola junto, para a lista não ficar espremida; a busca fica sempre no
    // mesmo lugar da lista e não perde o foco quando o resultado esvazia.
    val porData = estado.ordenacao.campo == CampoOrdenacao.DATA
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 8.dp)) {
        topo?.let { item(key = "topo", contentType = -1) { it() } }
        if (semLinhas) {
            item(key = "vazio", contentType = -2) {
                Box(Modifier.fillMaxWidth().heightIn(min = 240.dp)) {
                    SemLinhas(estado, linhas, carregandoPagina, onNovo, onLimparFiltros, onTentarNovamente)
                }
            }
            return@LazyColumn
        }
        items(
            count = linhas.itemCount,
            key =
                linhas.itemKey { linha ->
                    if (linha is LinhaLista.Item) linha.item.id else "dia:${(linha as LinhaLista.Cabecalho).data}"
                },
            contentType = { i -> if (linhas.peek(i) is LinhaLista.Cabecalho) 0 else 1 },
        ) { i ->
            // Itens que entram, saem ou mudam de lugar se movem em vez de pular.
            Column(
                Modifier.animateItem(
                    fadeInSpec = Movimento.medio(),
                    placementSpec = Movimento.medio(),
                    fadeOutSpec = Movimento.curto(),
                ),
            ) {
                when (val linha = linhas[i]) {
                    is LinhaLista.Cabecalho -> CabecalhoDia(linha.data)
                    is LinhaLista.Item -> {
                        // Por data, o dia já está no cabeçalho do grupo: a linha não repete a data.
                        LinhaLancamento(linha.item, onEditar, onDuplicar, onExcluir, mostrarData = !porData)
                        DivisorCartao()
                    }
                    null -> Box(Modifier.fillMaxWidth().heightIn(min = 64.dp))
                }
            }
        }
    }
}

/** Erro, carregando ou lista vazia, cada um com a sua mensagem. */
@Composable
private fun SemLinhas(
    estado: ListaUiState,
    linhas: LazyPagingItems<LinhaLista>,
    carregandoPagina: Boolean,
    onNovo: () -> Unit,
    onLimparFiltros: () -> Unit,
    onTentarNovamente: () -> Unit,
) {
    when {
        estado.erro || linhas.loadState.refresh is LoadState.Error ->
            EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
        estado.carregando || (carregandoPagina && linhas.itemCount == 0) -> Box(Modifier.fillMaxSize())
        linhas.itemCount == 0 && estado.filtro.ativo ->
            EstadoVazio(
                titulo = stringResource(R.string.sem_resultados_titulo),
                texto = stringResource(R.string.sem_resultados_texto),
                acao = stringResource(R.string.limpar_filtros),
                onAcao = onLimparFiltros,
            )
        linhas.itemCount == 0 && estado.temLancamentos ->
            EstadoVazio(
                titulo = stringResource(R.string.lancamentos_vazio_periodo, estado.periodo.rotulo()),
                texto = stringResource(R.string.vg_sem_dados_texto),
            )
        linhas.itemCount == 0 ->
            EstadoVazio(
                titulo = stringResource(R.string.lancamentos_vazio_titulo),
                texto = stringResource(if (estado.semContas) R.string.sem_contas else R.string.lancamentos_vazio_texto),
                acao = if (estado.semContas) null else stringResource(R.string.novo_lancamento),
                onAcao = onNovo,
            )
        else -> Box(Modifier.fillMaxSize())
    }
}
