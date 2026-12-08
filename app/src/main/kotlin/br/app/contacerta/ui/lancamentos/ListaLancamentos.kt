package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.ValorMonetario
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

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
) {
    val carregandoPagina = linhas.loadState.refresh is LoadState.Loading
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
        else ->
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 8.dp)) {
                items(
                    count = linhas.itemCount,
                    key =
                        linhas.itemKey { linha ->
                            if (linha is LinhaLista.Item) linha.item.id else "dia:${(linha as LinhaLista.Cabecalho).data}"
                        },
                    contentType = { i -> if (linhas.peek(i) is LinhaLista.Cabecalho) 0 else 1 },
                ) { i ->
                    when (val linha = linhas[i]) {
                        is LinhaLista.Cabecalho -> CabecalhoDia(linha.data)
                        is LinhaLista.Item -> {
                            LinhaLancamento(linha.item, onEditar, onDuplicar, onExcluir)
                            HorizontalDivider()
                        }
                        null -> Box(Modifier.fillMaxWidth().heightIn(min = 64.dp))
                    }
                }
            }
    }
}

private val DIAS_DA_SEMANA =
    mapOf(
        DayOfWeek.MONDAY to "Segunda-feira",
        DayOfWeek.TUESDAY to "Terça-feira",
        DayOfWeek.WEDNESDAY to "Quarta-feira",
        DayOfWeek.THURSDAY to "Quinta-feira",
        DayOfWeek.FRIDAY to "Sexta-feira",
        DayOfWeek.SATURDAY to "Sábado",
        DayOfWeek.SUNDAY to "Domingo",
    )

/** Cabeçalho de dia, ex.: "Terça-feira, 10/03/2026". */
@Composable
private fun CabecalhoDia(data: LocalDate) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Text(
            "${DIAS_DA_SEMANA.getValue(data.dayOfWeek)}, ${DataBr.formatar(data)}",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).semantics { heading() },
        )
    }
}

@Composable
private fun LinhaLancamento(
    item: ItemLancamento,
    onEditar: (String) -> Unit,
    onDuplicar: (String) -> Unit,
    onExcluir: (ItemLancamento) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val detalhe =
        item.transferenciaDePara?.let { (de, para) -> stringResource(R.string.transferencia_de_para, de, para) }
            ?: item.detalhe
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable { onEditar(item.id) }
                .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                item.descricao,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${DataBr.formatar(item.data)} • $detalhe",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.futuro) AssistChip(onClick = {}, label = { Text(stringResource(R.string.futuro)) })
        }
        val (estilo, prefixo) =
            when (item.tipo) {
                TipoItem.ENTRADA -> EstiloValor.ENTRADA to "+"
                TipoItem.SAIDA -> EstiloValor.SAIDA to "−"
                TipoItem.TRANSFERENCIA -> EstiloValor.TRANSFERENCIA to ""
                TipoItem.MISTO -> EstiloValor.SINAL to ""
            }
        ValorMonetario(item.valor, estilo = estilo, prefixo = prefixo)
        Box {
            val opcoes =
                stringResource(R.string.editar) + ", " + stringResource(R.string.duplicar) + ", " +
                    stringResource(R.string.excluir)
            IconButton(onClick = { menu = true }, modifier = Modifier.semantics { contentDescription = opcoes }) {
                Icon(Icons.Filled.MoreVert, contentDescription = null)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.editar)) }, onClick = {
                    menu = false
                    onEditar(item.id)
                })
                DropdownMenuItem(text = { Text(stringResource(R.string.duplicar)) }, onClick = {
                    menu = false
                    onDuplicar(item.id)
                })
                DropdownMenuItem(text = { Text(stringResource(R.string.excluir)) }, onClick = {
                    menu = false
                    onExcluir(item)
                })
            }
        }
    }
}
