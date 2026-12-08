package br.app.contacerta.ui.lancamentos

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import br.app.contacerta.R
import br.app.contacerta.data.repo.FormatoExportacao
import br.app.contacerta.domain.filter.CampoOrdenacao
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.ui.components.BarraTitulo
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.SeletorPeriodoBar
import br.app.contacerta.ui.components.ValorMonetario
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** Identificadores da consulta para testes de UI. */
object TagsLista {
    const val BUSCA = "lista_busca"
    const val FILTROS = "lista_filtros"
    const val LIMPAR = "lista_limpar_filtros"
    const val RODAPE = "lista_rodape"
    const val ORDEM_DATA = "lista_ordem_DATA"
    const val ORDEM_ENTRADA = "lista_ordem_ENTRADA"
    const val ORDEM_SAIDA = "lista_ordem_SAIDA"
}

/**
 * Lista de lançamentos com busca, filtros, ordenação e totais (US1, US3). A exclusão confirmada é
 * repassada a [onExcluido], que mostra o "Desfazer" num escopo que sobrevive à navegação (FR-003).
 */
@Composable
fun LancamentosScreen(
    onExcluido: (List<Lancamento>) -> Unit,
    onFalha: () -> Unit,
    onNovo: () -> Unit,
    onEditar: (String) -> Unit,
    onDuplicar: (String) -> Unit,
    onVoltar: () -> Unit,
    onMensagem: (String) -> Unit = {},
    viewModel: LancamentosViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val linhas = viewModel.linhas.collectAsLazyPagingItems()
    var painelAberto by rememberSaveable { mutableStateOf(false) }
    val contexto = LocalContext.current
    val recursos = LocalResources.current
    val salvarCsv =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(FormatoExportacao.CSV.tipoMime)) { uri ->
            uri?.let { viewModel.exportarPara(FormatoExportacao.CSV, it.toString()) }
        }
    val salvarXlsx =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(FormatoExportacao.XLSX.tipoMime)) { uri ->
            uri?.let { viewModel.exportarPara(FormatoExportacao.XLSX, it.toString()) }
        }
    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is EventoLista.Excluido -> onExcluido(evento.excluidos)
                EventoLista.FalhaExclusao -> onFalha()
                is EventoLista.Exportado ->
                    onMensagem(
                        recursos.getQuantityString(R.plurals.exportar_concluido, evento.linhas, evento.linhas),
                    )
                EventoLista.FalhaExportacao -> onMensagem(recursos.getString(R.string.exportar_erro))
                is EventoLista.Compartilhar -> {
                    val envio =
                        Intent(Intent.ACTION_SEND)
                            .setType(evento.tipoMime)
                            .putExtra(Intent.EXTRA_STREAM, Uri.parse(evento.uri))
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    contexto.startActivity(Intent.createChooser(envio, recursos.getString(R.string.exportar_compartilhar)))
                }
            }
        }
    }
    val exportarAgora by viewModel.exportacaoPendente.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        BarraTitulo(stringResource(R.string.nav_lancamentos), onVoltar)
        SeletorPeriodoBar(estado.periodo, estado.anos, viewModel::escolherMes, viewModel::escolherAno)
        BarraConsulta(
            estado = estado,
            onTexto = { t -> viewModel.filtrar { it.copy(texto = t) } },
            onOrdenar = viewModel::ordenarPor,
            onAbrirFiltros = { painelAberto = true },
            onLimpar = viewModel::limparFiltros,
            acoes = {
                ExportarMenu(
                    onSalvar = { f ->
                        val nome = viewModel.nomeSugerido(f)
                        if (f == FormatoExportacao.CSV) salvarCsv.launch(nome) else salvarXlsx.launch(nome)
                    },
                    onCompartilhar = viewModel::compartilhar,
                    abrirAgora = exportarAgora,
                    onAberto = viewModel::exportacaoAtendida,
                )
            },
        )
        Box(Modifier.weight(1f)) {
            LancamentosConteudo(
                estado = estado,
                linhas = linhas,
                onNovo = onNovo,
                onEditar = onEditar,
                onDuplicar = onDuplicar,
                onExcluir = viewModel::pedirExclusao,
                onLimparFiltros = viewModel::limparFiltros,
                onTentarNovamente = {
                    viewModel.tentarNovamente()
                    linhas.retry()
                },
            )
        }
        if (!estado.erro && estado.temLancamentos) RodapeTotais(estado)
    }
    if (painelAberto) {
        FiltrosSheet(
            estado = estado,
            onFiltrar = viewModel::filtrar,
            onLimpar = viewModel::limparFiltros,
            onFechar = { painelAberto = false },
        )
    }
    estado.confirmandoExclusao?.let { item ->
        ExcluirLancamentoDialog(item, onConfirmar = viewModel::confirmarExclusao, onCancelar = viewModel::cancelarExclusao)
    }
}

/** Busca, ordenação e acesso ao painel de filtros. */
@Composable
fun BarraConsulta(
    estado: ListaUiState,
    onTexto: (String) -> Unit,
    onOrdenar: (CampoOrdenacao) -> Unit,
    onAbrirFiltros: () -> Unit,
    onLimpar: () -> Unit,
    acoes: @Composable () -> Unit = {},
) {
    val f = estado.filtro
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = f.texto,
            onValueChange = onTexto,
            singleLine = true,
            label = { Text(stringResource(R.string.buscar)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (f.texto.isNotEmpty()) {
                    IconButton(onClick = {
                        onTexto("")
                    }) { Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.limpar_busca)) }
                }
            },
            modifier = Modifier.fillMaxWidth().testTag(TagsLista.BUSCA),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                CampoOrdenacao.DATA to R.string.ordem_data,
                CampoOrdenacao.ENTRADA to R.string.ordem_entrada,
                CampoOrdenacao.SAIDA to R.string.ordem_saida,
            ).forEach { (campo, rotulo) ->
                val ativo = estado.ordenacao.campo == campo
                val sentido = stringResource(if (estado.ordenacao.crescente) R.string.ordem_crescente else R.string.ordem_decrescente)
                val nome = stringResource(rotulo)
                val ordenarPor = stringResource(R.string.ordenar_por)
                FilterChip(
                    selected = ativo,
                    onClick = { onOrdenar(campo) },
                    label = { Text(nome) },
                    trailingIcon =
                        if (ativo) {
                            {
                                Icon(
                                    if (estado.ordenacao.crescente) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                    contentDescription = null,
                                )
                            }
                        } else {
                            null
                        },
                    modifier =
                        Modifier
                            .testTag("lista_ordem_${campo.name}")
                            .semantics { contentDescription = if (ativo) "$ordenarPor $nome, $sentido" else nome },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onAbrirFiltros, modifier = Modifier.testTag(TagsLista.FILTROS)) {
                Icon(Icons.Filled.FilterList, contentDescription = null)
                Text(
                    if (f.ativo) stringResource(R.string.filtros_ativos, f.criterios) else stringResource(R.string.filtros),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            if (f.ativo) {
                TextButton(onClick = onLimpar, modifier = Modifier.testTag(TagsLista.LIMPAR)) {
                    Text(stringResource(R.string.limpar_filtros))
                }
            }
            Spacer(Modifier.weight(1f))
            acoes()
        }
    }
}

/** Rodapé com quantidade e totais do filtro, sem transferências (US3-3). */
@Composable
fun RodapeTotais(estado: ListaUiState) {
    val t = estado.totais
    Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth().testTag(TagsLista.RODAPE)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(pluralStringResource(R.plurals.encontrados, t.quantidade, t.quantidade), style = MaterialTheme.typography.labelLarge)
            Text(
                stringResource(R.string.rodape_entradas, MoedaBr.formatar(t.entradas)) + "  •  " +
                    stringResource(R.string.rodape_saidas, MoedaBr.formatar(t.saidas)),
                style = MaterialTheme.typography.bodySmall,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.rodape_saldo), style = MaterialTheme.typography.bodySmall)
                ValorMonetario(t.saldo, estilo = EstiloValor.SINAL, textStyle = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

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
