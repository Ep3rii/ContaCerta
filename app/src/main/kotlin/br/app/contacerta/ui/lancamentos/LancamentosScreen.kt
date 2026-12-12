package br.app.contacerta.ui.lancamentos

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import br.app.contacerta.R
import br.app.contacerta.data.repo.FormatoExportacao
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.ui.components.ALTURA_BAIXA
import br.app.contacerta.ui.components.AcoesPeriodo
import br.app.contacerta.ui.components.CabecalhoPeriodo
import br.app.contacerta.ui.components.ResumoDaConta
import br.app.contacerta.ui.components.RodapeTotais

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
 * repassada a [onExcluido], que mostra o "Desfazer" num escopo que sobrevive à navegação (FR-003). Na aba Lançamentos
 * (spec 019), [onVoltar] é nulo e o topo mostra o ≡; no extrato de um banco, a seta de voltar.
 */
@Composable
fun LancamentosScreen(
    onExcluido: (List<Lancamento>) -> Unit,
    onFalha: () -> Unit,
    onNovo: () -> Unit,
    onEditar: (String) -> Unit,
    onDuplicar: (String) -> Unit,
    onVoltar: (() -> Unit)? = null,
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
    val foco = LocalFocusManager.current
    // Sem o foco, a caixa de busca aceita o texto vazio que vem do ViewModel.
    val limpar = {
        foco.clearFocus()
        viewModel.limparFiltros()
    }
    val baixa = LocalConfiguration.current.screenHeightDp.dp < ALTURA_BAIXA
    Column(Modifier.fillMaxSize()) {
        // Aberta a partir de um banco, a lista vira o extrato dele: o nome no título e os totais no topo.
        val conta = estado.filtro.contaId?.let { id -> estado.contas.firstOrNull { it.id == id } }
        CabecalhoPeriodo(
            conta?.nome ?: stringResource(R.string.nav_lancamentos),
            estado.periodo,
            estado.anos,
            AcoesPeriodo(
                viewModel::escolherMes,
                viewModel::escolherAno,
                viewModel::escolherModo,
                viewModel::moverPeriodo,
                viewModel::escolherDatas,
            ),
            onVoltar,
        )
        val mostrarRodape = !estado.erro && estado.temLancamentos && estado.filtro.contaId == null
        val topo: @Composable () -> Unit = {
            // Tela baixa: os totais rolam junto com a lista, em vez de ocupar o rodapé.
            if (baixa && mostrarRodape) RodapeTotais(estado)
            if (conta != null && !estado.erro) {
                ResumoDaConta(estado.saldos[conta.id] ?: conta.saldoInicial, conta.tipo == TipoConta.CARTAO_CREDITO, estado.totais)
            }
            BarraConsulta(
                estado = estado,
                onTexto = { t -> viewModel.filtrar { it.copy(texto = t) } },
                onOrdenar = viewModel::ordenarPor,
                onAbrirFiltros = { painelAberto = true },
                onLimpar = limpar,
                onFiltrar = viewModel::filtrar,
                acoes = {
                    ExportarMenu(
                        onSalvar = { f ->
                            val nome = viewModel.nomeSugerido(f)
                            if (f == FormatoExportacao.CSV) salvarCsv.launch(nome) else salvarXlsx.launch(nome)
                        },
                        onCompartilhar = viewModel::compartilhar,
                    )
                },
            )
        }
        if (!baixa) topo()
        Box(Modifier.weight(1f)) {
            LancamentosConteudo(
                estado = estado,
                linhas = linhas,
                onNovo = onNovo,
                onEditar = onEditar,
                onDuplicar = onDuplicar,
                onExcluir = viewModel::pedirExclusao,
                onLimparFiltros = limpar,
                onTentarNovamente = {
                    viewModel.tentarNovamente()
                    linhas.retry()
                },
                topo = if (baixa) topo else null,
            )
        }
        if (!baixa && mostrarRodape) RodapeTotais(estado)
    }
    if (painelAberto) {
        FiltrosSheet(
            estado = estado,
            onFiltrar = viewModel::filtrar,
            onLimpar = limpar,
            onFechar = { painelAberto = false },
        )
    }
    estado.confirmandoExclusao?.let { item ->
        if (item.parcela != null) {
            EscopoParcelaDialog(R.string.parcela_excluir_titulo, viewModel::confirmarExclusao, viewModel::cancelarExclusao, perigo = true)
        } else if (item.emSerie) {
            EscopoParcelaDialog(
                R.string.serie_excluir_titulo,
                viewModel::confirmarExclusao,
                viewModel::cancelarExclusao,
                perigo = true,
                serie = true,
            )
        } else {
            ExcluirLancamentoDialog(item, onConfirmar = { viewModel.confirmarExclusao() }, onCancelar = viewModel::cancelarExclusao)
        }
    }
}
