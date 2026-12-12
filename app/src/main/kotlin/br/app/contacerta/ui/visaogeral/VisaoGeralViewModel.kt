package br.app.contacerta.ui.visaogeral

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.domain.calc.RankingCategorias
import br.app.contacerta.domain.repo.ResumoRepository
import br.app.contacerta.ui.periodo.ControlePeriodo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import javax.inject.Inject

/**
 * Indicadores, gráfico e maiores categorias do período global (FR-006–FR-009), recalculados quando o
 * período ou os lançamentos mudam.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class VisaoGeralViewModel
    @Inject
    constructor(
        private val controlePeriodo: ControlePeriodo,
        private val resumos: ResumoRepository,
        private val fontes: FontesRelatorio,
    ) : ViewModel() {
        private val tentativa = MutableStateFlow(0)

        val estado: StateFlow<VisaoGeralUiState> =
            tentativa
                .flatMapLatest { indicadores() }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    VisaoGeralUiState(periodo = controlePeriodo.ultimo),
                )

        private fun indicadores(): Flow<VisaoGeralUiState> =
            controlePeriodo.estado
                .flatMapLatest { ep ->
                    combine(
                        resumos.observarResumo(ep.periodo),
                        resumos.observarGrafico(ep.periodo),
                        resumos.observarDespesasPorCategoria(ep.periodo),
                        resumos.observarDespesasPorForma(ep.periodo),
                        combine(fontes.observar(ep.periodo), fontes.observarRegra(ep.periodo), ::Pair),
                    ) { resumo, grafico, categorias, formas, (relatorio, regra) ->
                        VisaoGeralUiState(
                            carregando = false,
                            periodo = ep.periodo,
                            anos = ep.anos,
                            resumo = resumo,
                            grafico = grafico,
                            categorias = RankingCategorias.rosca(categorias),
                            formas = formas.toList().sortedByDescending { it.second.cents },
                            relatorio = relatorio,
                            regra = regra,
                        )
                    }
                }.catch { e ->
                    // Falha ao ler o banco: estado de erro com "Tentar novamente", em vez de derrubar o app.
                    RegistroDeEventos.aviso("falha_carregar_visao_geral", e)
                    emit(VisaoGeralUiState(carregando = false, erro = true))
                }

        fun tentarNovamente() {
            tentativa.value++
        }

        fun escolherMes(mes: Int) {
            viewModelScope.launch { controlePeriodo.escolherMes(mes) }
        }

        fun escolherAno(ano: Int) {
            viewModelScope.launch { controlePeriodo.escolherAno(ano) }
        }

        fun escolherModo(modo: ModoPeriodo) {
            viewModelScope.launch { controlePeriodo.escolherModo(modo) }
        }

        fun escolherDatas(
            inicio: LocalDate,
            fim: LocalDate,
        ) {
            viewModelScope.launch { controlePeriodo.escolherDatas(inicio, fim) }
        }

        fun mover(passos: Int) {
            viewModelScope.launch { controlePeriodo.mover(passos) }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
