package br.app.contacerta.ui.lancamentos

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import br.app.contacerta.R
import br.app.contacerta.data.repo.FormatoExportacao
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.ui.components.BarraTitulo
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.SeletorPeriodoBar
import br.app.contacerta.ui.components.ValorMonetario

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
