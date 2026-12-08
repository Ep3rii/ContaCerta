package br.app.contacerta.ui.inicio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResultadoFaixa
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.components.BarraProporcao
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.LinhaUnica
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Início (spec 003, US2): saldo, mês atual, ações rápidas, regra 50/30/20 e últimas transações. */
@Composable
fun InicioScreen(
    acoes: AcoesInicio,
    viewModel: InicioViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.conferirNuvem() }
    InicioConteudo(estado, acoes, viewModel::tentarNovamente)
}

/** Conteúdo sem ViewModel (usado nos screenshots). */
@Composable
fun InicioConteudo(
    estado: InicioUiState,
    acoes: AcoesInicio,
    onTentarNovamente: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CabecalhoInicio(estado, acoes)
        when {
            estado.carregando -> Unit
            estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
            else -> {
                CartaoSaldo(estado, acoes)
                AcoesRapidas(acoes.onNovo)
                CartaoRegra(estado.regra, acoes.onRegra)
                UltimasTransacoes(estado.ultimas, acoes)
            }
        }
    }
}

@Composable
private fun AcoesRapidas(onNovo: (TipoLancamento) -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val m = Modifier.weight(1f)
        Acao(
            R.string.inicio_entrada,
            Icons.Filled.SouthWest,
            c.primaryContainer to c.primary,
            m.testTag(TagsInicio.acao(TipoLancamento.ENTRADA)),
        ) {
            onNovo(TipoLancamento.ENTRADA)
        }
        Acao(R.string.inicio_saida, Icons.Filled.NorthEast, c.errorContainer to c.error, m.testTag(TagsInicio.acao(TipoLancamento.SAIDA))) {
            onNovo(TipoLancamento.SAIDA)
        }
        Acao(
            R.string.inicio_transferir,
            Icons.Filled.SwapHoriz,
            c.tertiaryContainer to c.tertiary,
            m.testTag(TagsInicio.acao(TipoLancamento.TRANSFERENCIA)),
        ) { onNovo(TipoLancamento.TRANSFERENCIA) }
    }
}

@Composable
private fun Acao(
    rotulo: Int,
    icone: ImageVector,
    cores: Pair<Color, Color>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(40.dp).background(cores.first, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icone, contentDescription = null, tint = cores.second, modifier = Modifier.size(22.dp))
            }
            LinhaUnica(stringResource(rotulo), MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun CartaoRegra(
    regra: ResultadoRegra,
    onDetalhes: () -> Unit,
) {
    Cartao(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TituloComAcao(R.string.inicio_regra, R.string.inicio_ver_detalhes, onDetalhes)
            if (regra.semReceitas) {
                Text(stringResource(R.string.inicio_regra_sem_receitas), style = MaterialTheme.typography.bodyMedium)
            } else {
                regra.faixas.forEach { Faixa(it, regra.receitas) }
            }
        }
    }
}

@Composable
private fun Faixa(
    f: ResultadoFaixa,
    receitas: Money,
) {
    val marca = LocalCoresMarca.current
    val cor =
        when (f.faixa) {
            FaixaRegra.DESEJOS -> marca.desejos
            FaixaRegra.FUTURO -> marca.futuro
            else -> MaterialTheme.colorScheme.secondary
        }
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Com a fonte ampliada, o percentual desce para a linha de baixo em vez de quebrar o nome.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(f.faixa.rotulo()), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.inicio_faixa, PercentualBr.formatar(f.realizado, receitas), f.meta),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BarraProporcao(f.realizado.cents.toFloat() / receitas.cents, cor)
    }
}

@Composable
internal fun TituloComAcao(
    titulo: Int,
    acao: Int,
    onAcao: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(titulo), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        TextButton(onClick = onAcao, modifier = modifier) { Text(stringResource(acao)) }
    }
}
