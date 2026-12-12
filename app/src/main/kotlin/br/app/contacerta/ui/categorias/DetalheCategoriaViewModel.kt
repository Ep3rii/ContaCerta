package br.app.contacerta.ui.categorias

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.domain.calc.DetalheCategoria
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.ResumoRepository
import br.app.contacerta.ui.periodo.ControlePeriodo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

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
        private val categoriaId: String = requireNotNull(estadoSalvo.get<String>(ARG_ID)) { "Rota sem o argumento $ARG_ID" }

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
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DetalheUiState(periodo = controlePeriodo.ultimo))

        companion object {
            /** Argumento de navegação com o id da categoria. */
            const val ARG_ID = "categoriaId"
            private const val STOP_TIMEOUT_MS = 5_000L
        }
    }
