package br.app.contacerta.ui.visaogeral

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.RankingCategorias
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.components.AcoesPeriodo
import br.app.contacerta.ui.components.BarraProporcao
import br.app.contacerta.ui.components.CabecalhoPeriodo
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.GraficoBarrasMensal
import br.app.contacerta.ui.components.LinhaUnica
import br.app.contacerta.ui.components.ValorMonetario
import br.app.contacerta.ui.theme.CoresEscuras
import br.app.contacerta.ui.theme.LocalCoresFinanceiras
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Aba Relatórios (US2 da spec 001, com o visual da spec 003). */
@Composable
fun VisaoGeralScreen(
    onAbrirCategoria: (Id) -> Unit,
    viewModel: VisaoGeralViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    VisaoGeralConteudo(
        estado,
        AcoesPeriodo(viewModel::escolherMes, viewModel::escolherAno, viewModel::escolherModo, viewModel::mover, viewModel::escolherDatas),
        onAbrirCategoria = onAbrirCategoria,
        onTentarNovamente = viewModel::tentarNovamente,
    )
}

/** Conteúdo sem estado dos relatórios (usado também nos testes de screenshot). */
@Composable
fun VisaoGeralConteudo(
    estado: VisaoGeralUiState,
    periodo: AcoesPeriodo = AcoesPeriodo(),
    onAbrirCategoria: (Id) -> Unit = {},
    onTentarNovamente: () -> Unit = {},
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
            else -> Indicadores(estado, onAbrirCategoria)
        }
    }
}

@Composable
private fun Indicadores(
    estado: VisaoGeralUiState,
    onAbrirCategoria: (Id) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Totais(estado.resumo)
        estado.grafico?.let { g ->
            Secao(stringResource(R.string.vg_grafico_mensal), stringResource(R.string.vg_grafico_mensal_ano, g.ano)) {
                GraficoBarrasMensal(g)
            }
        }
        Secao(stringResource(R.string.vg_categorias)) {
            if (estado.semDespesas) Text(stringResource(R.string.vg_sem_despesas)) else Categorias(estado.categorias, onAbrirCategoria)
        }
    }
}

/** Receitas, despesas e o que sobrou; embaixo, transferências e quantidade de lançamentos. */
@Composable
private fun Totais(r: Resumo) {
    val resultado = stringResource(if (r.resultado.isNegative) R.string.vg_faltou else R.string.vg_sobrou)
    val cartoes: List<@Composable (Modifier) -> Unit> =
        listOf(
            { m -> Total(stringResource(R.string.vg_receitas), r.receitas, EstiloValor.ENTRADA, m) },
            { m -> Total(stringResource(R.string.vg_despesas), r.despesas, EstiloValor.SAIDA, m) },
            // US2-1: verde se ≥ 0, vermelho se < 0.
            { m -> Total(resultado, r.resultado, EstiloValor.SINAL, m, destaque = true) },
        )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Com a fonte ampliada (FR-037), um embaixo do outro: lado a lado os valores ficariam minúsculos.
        if (LocalDensity.current.fontScale > FONTE_EMPILHAR) {
            cartoes.forEach { it(Modifier.fillMaxWidth()) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { cartoes.forEach { it(Modifier.weight(1f)) } }
        }
        val estilo = MaterialTheme.typography.bodySmall
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.vg_transferido), style = estilo)
            ValorMonetario(r.transferido, estilo = EstiloValor.TRANSFERENCIA, textStyle = estilo)
        }
        Text(pluralStringResource(R.plurals.contas_lancamentos, r.quantidade, r.quantidade), style = estilo)
    }
}

@Composable
private fun Total(
    titulo: String,
    valor: Money,
    estilo: EstiloValor,
    modifier: Modifier,
    destaque: Boolean = false,
) {
    val c = MaterialTheme.colorScheme
    val marca = LocalCoresMarca.current
    // O cartão em destaque é escuro nos dois temas, então usa sempre os tons de valores do tema escuro.
    CompositionLocalProvider(LocalCoresFinanceiras provides if (destaque) CoresEscuras else LocalCoresFinanceiras.current) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (destaque) marca.destaque else c.surfaceContainerLowest,
            border = BorderStroke(1.dp, if (destaque) marca.bordaDestaque else c.outlineVariant),
            modifier = modifier,
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val cor = if (destaque) marca.sobreDestaqueSuave else c.onSurfaceVariant
                LinhaUnica(titulo, MaterialTheme.typography.bodySmall.copy(color = cor))
                ValorMonetario(valor, estilo = estilo, textStyle = MaterialTheme.typography.titleMedium, umaLinha = true)
            }
        }
    }
}

@Composable
private fun Secao(
    titulo: String,
    subtitulo: String? = null,
    conteudo: @Composable () -> Unit,
) {
    Cartao(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            subtitulo?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            conteudo()
        }
    }
}

/** Maiores categorias de despesa, com barra proporcional à maior (US2-4). Tocar abre o detalhe da categoria. */
@Composable
private fun Categorias(
    itens: List<TotalCategoria>,
    onAbrir: (Id) -> Unit,
) {
    val total = RankingCategorias.total(itens)
    val maior = itens.maxOf { it.valor.cents }.coerceAtLeast(1)
    Column {
        itens.forEach { c ->
            val id = c.categoriaId
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(if (id == null) Modifier else Modifier.clickable { onAbrir(id) })
                    .heightIn(min = 48.dp)
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${c.nome} · ${PercentualBr.formatar(c.valor, total)}", style = MaterialTheme.typography.bodyMedium)
                    ValorMonetario(c.valor, textStyle = MaterialTheme.typography.titleSmall)
                }
                val cor = if (id == null) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.secondary
                BarraProporcao(c.valor.cents.toFloat() / maior, cor)
            }
        }
    }
}

private const val FONTE_EMPILHAR = 1.3f
