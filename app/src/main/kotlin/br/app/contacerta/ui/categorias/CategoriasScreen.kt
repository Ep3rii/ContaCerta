package br.app.contacerta.ui.categorias

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.components.AcoesPeriodo
import br.app.contacerta.ui.components.CabecalhoPeriodo
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.ValorMonetario
import br.app.contacerta.ui.theme.CoresEscuras
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Aba 50/30/20 (US6, com o visual da spec 003): regra, alertas e despesas por categoria (toque abre o detalhe). */
@Composable
fun CategoriasScreen(
    onAbrirCategoria: (Id) -> Unit,
    onAjustarMetas: () -> Unit,
    onNovaSaida: () -> Unit,
    viewModel: CategoriasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    CategoriasConteudo(
        estado,
        AcoesRegra(
            onAbrirCategoria,
            onAjustarMetas,
            onNovaSaida,
            viewModel::tentarNovamente,
            AcoesPeriodo(
                viewModel::escolherMes,
                viewModel::escolherAno,
                viewModel::escolherModo,
                viewModel::mover,
                viewModel::escolherDatas,
            ),
        ),
    )
}

/** Conteúdo sem estado (usado também nos screenshots). */
@Composable
fun CategoriasConteudo(
    estado: CategoriasUiState,
    acoes: AcoesRegra = AcoesRegra(),
) {
    Column(Modifier.fillMaxSize()) {
        CabecalhoPeriodo(stringResource(R.string.regra_titulo), estado.periodo, estado.anos, acoes.periodo)
        when {
            estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = acoes.onTentarNovamente)
            estado.carregando -> Unit
            else ->
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                ) {
                    item { ResumoRegra(estado, acoes) }
                    items(estado.despesas, key = {
                        it.categoriaId ?: it.nome
                    }) { LinhaCategoria(it, estado.totalDespesas, acoes.onAbrirCategoria) }
                }
        }
    }
}

@Composable
internal fun FaixaRegra.cor(): Color =
    when (this) {
        FaixaRegra.NECESSIDADES -> MaterialTheme.colorScheme.secondary
        FaixaRegra.DESEJOS -> LocalCoresMarca.current.desejos
        FaixaRegra.FUTURO -> LocalCoresMarca.current.futuro
        FaixaRegra.NENHUMA -> MaterialTheme.colorScheme.outline
    }

/**
 * Quanto falta para a meta do Futuro. Leva a uma nova saída, e não a uma transferência: transferências entre
 * contas próprias ficam fora da regra (FR-008).
 */
@Composable
internal fun CartaoFuturo(
    falta: Money,
    onNovaSaida: () -> Unit,
) {
    val marca = LocalCoresMarca.current
    Surface(
        onClick = onNovaSaida,
        shape = MaterialTheme.shapes.large,
        color = marca.destaque,
        contentColor = marca.sobreDestaque,
        border = BorderStroke(1.dp, marca.bordaDestaque),
        modifier = Modifier.fillMaxWidth().testTag(TagsCategorias.GUARDAR),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Filled.Savings, contentDescription = null, tint = CoresEscuras.entrada)
            Column {
                Text(stringResource(R.string.regra_guardar, valorTexto(falta)), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.regra_guardar_como),
                    style = MaterialTheme.typography.bodySmall,
                    color = marca.sobreDestaqueSuave,
                )
            }
        }
    }
}

@Composable
private fun LinhaCategoria(
    c: TotalCategoria,
    total: Money,
    onAbrir: (Id) -> Unit,
) {
    val abrir = stringResource(R.string.categoria_detalhe_abrir, c.nome)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = c.categoriaId != null, onClickLabel = abrir) { c.categoriaId?.let(onAbrir) }
            .padding(vertical = 10.dp)
            .testTag(TagsCategorias.categoria(c.categoriaId)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(c.nome, style = MaterialTheme.typography.bodyLarge)
            Text(PercentualBr.formatar(c.valor, total), style = MaterialTheme.typography.bodySmall)
        }
        ValorMonetario(c.valor, estilo = EstiloValor.SAIDA, umaLinha = true)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}
