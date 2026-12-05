package br.app.contacerta.ui.categorias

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import br.app.contacerta.R
import br.app.contacerta.domain.calc.DetalheCategoria
import br.app.contacerta.domain.calc.ItemDetalhe
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.ResumoRepository
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.ValorMonetario
import br.app.contacerta.ui.periodo.ControlePeriodo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Estado do detalhe de uma categoria (FR-021). */
data class DetalheUiState(
    val carregando: Boolean = true,
    val nome: String = "",
    val periodo: Periodo = Periodo.TODOS,
    val itens: List<ItemDetalhe> = emptyList(),
) {
    val total: Money get() = DetalheCategoria.total(itens)
}

/** Despesas de uma categoria por subcategoria, no período global. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DetalheCategoriaViewModel
    @Inject
    constructor(
        resumos: ResumoRepository,
        cadastros: CadastroRepository,
        controlePeriodo: ControlePeriodo,
        estadoSalvo: SavedStateHandle,
    ) : ViewModel() {
        private val categoriaId: String = requireNotNull(estadoSalvo.get<String>(ARG_ID))

        val estado: StateFlow<DetalheUiState> =
            controlePeriodo.estado
                .flatMapLatest { ep ->
                    combine(
                        resumos.observarDespesasPorSubcategoria(ep.periodo, categoriaId),
                        cadastros.observarSubcategorias(),
                        cadastros.observarCategorias(),
                    ) { porSub, subs, cats ->
                        DetalheUiState(
                            carregando = false,
                            nome = cats.firstOrNull { it.id == categoriaId }?.nome.orEmpty(),
                            periodo = ep.periodo,
                            itens = DetalheCategoria.calcular(porSub, subs),
                        )
                    }
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DetalheUiState())

        companion object {
            /** Argumento de navegação com o id da categoria. */
            const val ARG_ID = "categoriaId"
            private const val STOP_TIMEOUT_MS = 5_000L
        }
    }

/** Detalhamento de uma categoria por subcategoria, com valor e percentual (US6-4). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalheCategoriaScreen(
    onVoltar: () -> Unit,
    viewModel: DetalheCategoriaViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detalhe_titulo, estado.nome)) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
            )
        },
    ) { padding -> if (!estado.carregando) DetalheConteudo(estado, Modifier.padding(padding)) }
}

/** Lista do detalhe (sem estado). */
@Composable
fun DetalheConteudo(
    estado: DetalheUiState,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item { Text(estado.periodo.rotulo(), style = MaterialTheme.typography.bodySmall) }
        if (estado.itens.isEmpty()) {
            item { Text(stringResource(R.string.detalhe_vazio), modifier = Modifier.padding(vertical = 16.dp)) }
        } else {
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(stringResource(R.string.vg_despesas), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    ValorMonetario(
                        estado.total,
                        estilo = EstiloValor.SAIDA,
                        textStyle = MaterialTheme.typography.titleMedium,
                        umaLinha = true,
                    )
                }
            }
            items(estado.itens, key = { it.subcategoriaId ?: "" }) { item ->
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (item.subcategoriaId ==
                                null
                            ) {
                                stringResource(R.string.sem_subcategoria)
                            } else {
                                item.nome
                            },
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(PercentualBr.formatar(item.valor, estado.total), style = MaterialTheme.typography.bodySmall)
                    }
                    ValorMonetario(item.valor, estilo = EstiloValor.SAIDA, umaLinha = true)
                }
                HorizontalDivider()
            }
        }
    }
}
