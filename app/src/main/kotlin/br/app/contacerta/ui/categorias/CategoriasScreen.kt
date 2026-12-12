package br.app.contacerta.ui.categorias

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.components.AcoesPeriodo
import br.app.contacerta.ui.components.CabecalhoPeriodo
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.DivisorCartao
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.LinhaTotal
import br.app.contacerta.ui.theme.Movimento

/**
 * Regra 50/30/20 (US6, com o visual da spec 003): regra, alertas e despesas por categoria (toque abre o detalhe). Desde a
 * spec 019, é uma das vistas da aba Relatórios; [vistas] desenha a faixa que troca de vista.
 */
@Composable
fun CategoriasScreen(
    onAbrirCategoria: (Id) -> Unit,
    onAjustarMetas: () -> Unit,
    onGuardar: () -> Unit,
    vistas: @Composable () -> Unit = {},
    viewModel: CategoriasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    CategoriasConteudo(
        estado,
        AcoesRegra(
            onAbrirCategoria,
            onAjustarMetas,
            onGuardar,
            viewModel::tentarNovamente,
            AcoesPeriodo(
                viewModel::escolherMes,
                viewModel::escolherAno,
                viewModel::escolherModo,
                viewModel::mover,
                viewModel::escolherDatas,
            ),
        ),
        vistas,
    )
}

/** Conteúdo sem estado (usado também nos screenshots). */
@Composable
fun CategoriasConteudo(
    estado: CategoriasUiState,
    acoes: AcoesRegra = AcoesRegra(),
    vistas: @Composable () -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        CabecalhoPeriodo(stringResource(R.string.nav_relatorios), estado.periodo, estado.anos, acoes.periodo)
        vistas()
        when {
            estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = acoes.onTentarNovamente)
            estado.carregando -> Unit
            else ->
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                ) {
                    item { ResumoRegra(estado, acoes) }
                    if (estado.despesas.isNotEmpty()) {
                        // Num cartão, como as listas de Relatórios (spec 012).
                        item(key = "despesas") {
                            Cartao(Modifier.fillMaxWidth().animateItem(placementSpec = Movimento.medio())) {
                                estado.despesas.forEachIndexed { i, c ->
                                    if (i > 0) DivisorCartao()
                                    key(c.categoriaId ?: c.nome) {
                                        LinhaTotal(
                                            c.nome,
                                            c.valor,
                                            estado.totalDespesas,
                                            Modifier.testTag(TagsCategorias.categoria(c.categoriaId)),
                                            rotuloClique = stringResource(R.string.categoria_detalhe_abrir, c.nome),
                                            onClick = c.categoriaId?.let { id -> { acoes.onAbrirCategoria(id) } },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
        }
    }
}
