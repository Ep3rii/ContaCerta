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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.SeletorPeriodoBar
import br.app.contacerta.ui.components.ValorMonetario

/**
 * Lista de lançamentos. A exclusão confirmada é repassada a [onExcluido], que mostra o "Desfazer" num
 * escopo que sobrevive à navegação (FR-003).
 */
@Composable
fun LancamentosScreen(
    onExcluido: (List<Lancamento>) -> Unit,
    onFalha: () -> Unit,
    onNovo: () -> Unit,
    onEditar: (String) -> Unit,
    onDuplicar: (String) -> Unit,
    viewModel: LancamentosViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is EventoLista.Excluido -> onExcluido(evento.excluidos)
                EventoLista.FalhaExclusao -> onFalha()
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        SeletorPeriodoBar(estado.periodo, estado.anos, viewModel::escolherMes, viewModel::escolherAno)
        LancamentosConteudo(
            estado = estado,
            onNovo = onNovo,
            onEditar = onEditar,
            onDuplicar = onDuplicar,
            onExcluir = viewModel::pedirExclusao,
            onTentarNovamente = viewModel::tentarNovamente,
        )
    }
    estado.confirmandoExclusao?.let { item ->
        ExcluirLancamentoDialog(item, onConfirmar = viewModel::confirmarExclusao, onCancelar = viewModel::cancelarExclusao)
    }
}

/** Conteúdo sem estado (usado também nos testes de screenshot). */
@Composable
fun LancamentosConteudo(
    estado: ListaUiState,
    onNovo: () -> Unit,
    onEditar: (String) -> Unit,
    onDuplicar: (String) -> Unit,
    onExcluir: (ItemLancamento) -> Unit,
    onTentarNovamente: () -> Unit = {},
) {
    when {
        estado.carregando -> Box(Modifier.fillMaxSize())
        estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
        estado.itens.isEmpty() && estado.vazioSoNoPeriodo ->
            EstadoVazio(
                titulo = stringResource(R.string.lancamentos_vazio_periodo, estado.periodo.rotulo()),
                texto = stringResource(R.string.vg_sem_dados_texto),
            )
        estado.itens.isEmpty() ->
            EstadoVazio(
                titulo = stringResource(R.string.lancamentos_vazio_titulo),
                texto = stringResource(if (estado.semContas) R.string.sem_contas else R.string.lancamentos_vazio_texto),
                acao = if (estado.semContas) null else stringResource(R.string.novo_lancamento),
                onAcao = onNovo,
            )
        else ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 88.dp),
            ) {
                items(estado.itens, key = { it.id }) { item ->
                    LinhaLancamento(item, onEditar, onDuplicar, onExcluir)
                    HorizontalDivider()
                }
            }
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
