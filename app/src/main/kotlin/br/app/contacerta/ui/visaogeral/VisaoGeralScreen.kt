package br.app.contacerta.ui.visaogeral

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.GraficoBarrasMensal
import br.app.contacerta.ui.components.GraficoRosca
import br.app.contacerta.ui.components.SeletorPeriodoBar
import br.app.contacerta.ui.components.ValorMonetario

@Composable
fun VisaoGeralScreen(viewModel: VisaoGeralViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    VisaoGeralConteudo(
        estado,
        onMes = viewModel::escolherMes,
        onAno = viewModel::escolherAno,
        onTentarNovamente = viewModel::tentarNovamente,
    )
}

/** Conteúdo sem estado da visão geral (usado também nos testes de screenshot). */
@Composable
fun VisaoGeralConteudo(
    estado: VisaoGeralUiState,
    onMes: (Int) -> Unit,
    onAno: (Int) -> Unit,
    onTentarNovamente: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        SeletorPeriodoBar(estado.periodo, estado.anos, onMes, onAno)
        when {
            estado.carregando -> Unit
            estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
            estado.vazio ->
                EstadoVazio(
                    titulo = stringResource(R.string.vg_sem_dados_titulo),
                    texto = stringResource(R.string.vg_sem_dados_texto),
                )
            else -> Indicadores(estado)
        }
    }
}

@Composable
private fun Indicadores(estado: VisaoGeralUiState) {
    val r = estado.resumo
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kpi(stringResource(R.string.vg_receitas), r.receitas, EstiloValor.ENTRADA, Modifier.weight(1f))
            Kpi(stringResource(R.string.vg_despesas), r.despesas, EstiloValor.SAIDA, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // US2-1: Resultado verde se ≥ 0, vermelho se < 0.
            Kpi(stringResource(R.string.vg_resultado), r.resultado, EstiloValor.SINAL, Modifier.weight(1f))
            Kpi(
                stringResource(R.string.vg_transferido),
                r.transferido,
                EstiloValor.TRANSFERENCIA,
                Modifier.weight(1f),
                legenda = stringResource(R.string.vg_transferido_desc),
            )
        }
        Cartao(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.vg_lancamentos), style = MaterialTheme.typography.labelLarge)
                Text(r.quantidade.toString(), style = MaterialTheme.typography.headlineSmall)
            }
        }
        estado.grafico?.let { g ->
            Secao(stringResource(R.string.vg_grafico_mensal), stringResource(R.string.vg_grafico_mensal_ano, g.ano)) {
                GraficoBarrasMensal(g)
            }
        }
        Secao(stringResource(R.string.vg_rosca)) {
            if (estado.semDespesas) Text(stringResource(R.string.vg_sem_despesas)) else GraficoRosca(estado.rosca)
        }
        Secao(stringResource(R.string.vg_ranking)) {
            if (estado.semDespesas) Text(stringResource(R.string.vg_sem_despesas)) else Ranking(estado.ranking)
        }
    }
}

@Composable
private fun Kpi(
    titulo: String,
    valor: Money,
    estilo: EstiloValor,
    modifier: Modifier = Modifier,
    legenda: String? = null,
) {
    Cartao(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(
                titulo,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize),
            )
            ValorMonetario(valor, estilo = estilo, textStyle = MaterialTheme.typography.titleMedium, umaLinha = true)
            legenda?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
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
            Text(titulo, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
            subtitulo?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            conteudo()
        }
    }
}

/** Ranking das 8 maiores categorias com barra proporcional (US2-4). */
@Composable
private fun Ranking(itens: List<TotalCategoria>) {
    val maior = itens.maxOfOrNull { it.valor.cents }?.coerceAtLeast(1) ?: 1
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itens.forEach { c ->
            Column {
                // Nome e valor em linhas separadas: com fonte ampliada nenhum dos dois some.
                Text(c.nome, maxLines = 2, overflow = TextOverflow.Ellipsis)
                ValorMonetario(c.valor, textStyle = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(
                    progress = { c.valor.cents.toFloat() / maior },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = MaterialTheme.colorScheme.error,
                    drawStopIndicator = {},
                )
            }
        }
    }
}
