package br.app.contacerta.ui.visaogeral

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Agrupamento
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.components.AcoesPeriodo
import br.app.contacerta.ui.components.BotaoExportarRelatorio
import br.app.contacerta.ui.components.CabecalhoPeriodo
import br.app.contacerta.ui.components.CartaoSecao
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.GraficoBarras
import br.app.contacerta.ui.components.RankingDespesas
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TotaisDoPeriodo
import br.app.contacerta.ui.lancamentos.rotulo

/** Aba Relatórios (US2 da spec 001, com o visual da spec 003). */
@Composable
fun VisaoGeralScreen(
    onAbrirCategoria: (Id) -> Unit,
    onMensagem: (String) -> Unit = {},
    viewModel: VisaoGeralViewModel = hiltViewModel(),
    exportar: ExportarRelatorioViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    VisaoGeralConteudo(
        estado,
        AcoesPeriodo(viewModel::escolherMes, viewModel::escolherAno, viewModel::escolherModo, viewModel::mover, viewModel::escolherDatas),
        onAbrirCategoria = onAbrirCategoria,
        onTentarNovamente = viewModel::tentarNovamente,
        exportarRelatorio = lembrarExportacaoDoRelatorio(exportar, onMensagem),
    )
}

/** Conteúdo sem estado dos relatórios (usado também nos testes de screenshot). */
@Composable
fun VisaoGeralConteudo(
    estado: VisaoGeralUiState,
    periodo: AcoesPeriodo = AcoesPeriodo(),
    onAbrirCategoria: (Id) -> Unit = {},
    onTentarNovamente: () -> Unit = {},
    exportarRelatorio: AcoesExportarRelatorio = AcoesExportarRelatorio(),
) {
    Column(Modifier.fillMaxSize()) {
        CabecalhoPeriodo(stringResource(R.string.nav_relatorios), estado.periodo, estado.anos, periodo)
        when {
            estado.carregando -> Unit
            estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
            estado.vazio ->
                EstadoVazio(
                    titulo = stringResource(R.string.vg_sem_dados_titulo),
                    texto = stringResource(R.string.vg_sem_dados_texto),
                )
            else -> Indicadores(estado, onAbrirCategoria, exportarRelatorio)
        }
    }
}

@Composable
private fun Indicadores(
    estado: VisaoGeralUiState,
    onAbrirCategoria: (Id) -> Unit,
    exportar: AcoesExportarRelatorio,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TotaisDoPeriodo(estado.resumo)
        BotaoExportarRelatorio(exportar.onSalvar, exportar.onCompartilhar)
        BlocoComparacao(estado.relatorio)
        estado.grafico?.let { g ->
            // Em "Todo o período", o subtítulo diz de quando a quando vão os lançamentos.
            val subtitulo =
                if (estado.periodo.intervalo() ==
                    null
                ) {
                    Periodo.entre(g.intervalo.start, g.intervalo.endInclusive).rotulo()
                } else {
                    null
                }
            CartaoSecao(stringResource(TITULOS.getValue(g.agrupamento)), subtitulo) { GraficoBarras(g) }
        }
        CartaoSecao(stringResource(R.string.vg_categorias)) {
            if (estado.semDespesas) {
                TextoCorpo(
                    stringResource(R.string.vg_sem_despesas),
                )
            } else {
                RankingDespesas(estado.categorias, onAbrirCategoria)
            }
        }
        if (estado.formas.isNotEmpty()) {
            val formas =
                estado.formas.map { (forma, valor) ->
                    TotalCategoria(
                        "forma_$forma",
                        stringResource(
                            forma?.rotulo() ?: R.string.forma_nao_informada,
                        ),
                        valor,
                    )
                }
            CartaoSecao(stringResource(R.string.vg_formas)) { RankingDespesas(formas, onAbrir = null) }
        }
        BlocosDetalhados(estado.relatorio, estado.regra)
    }
}

private val TITULOS: Map<Agrupamento, Int> =
    mapOf(
        Agrupamento.DIA to R.string.vg_grafico_dia,
        Agrupamento.SEMANA to R.string.vg_grafico_semana,
        Agrupamento.MES to R.string.vg_grafico_mes,
        Agrupamento.ANO to R.string.vg_grafico_ano,
    )
