package br.app.contacerta.ui.visaogeral

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.domain.calc.GraficoAno
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.RankingCategorias
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.TotalCategoria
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
import timber.log.Timber
import javax.inject.Inject

/** Estado da visão geral do período (US2). */
data class VisaoGeralUiState(
    val carregando: Boolean = true,
    val periodo: Periodo = Periodo.TODOS,
    val anos: List<Int> = emptyList(),
    val resumo: Resumo = Resumo.VAZIO,
    val grafico: GraficoAno? = null,
    /** As 7 maiores categorias de despesa e "Outras" (regra R3). */
    val categorias: List<TotalCategoria> = emptyList(),
    val erro: Boolean = false,
) {
    /**
     * Nenhum lançamento em nenhum período: a tela inteira mostra o estado vazio explicativo. Um período sem
     * lançamentos, com dados em outros, mostra os indicadores zerados e o gráfico do ano (US2-3).
     */
    val vazio: Boolean get() = !carregando && !erro && anos.isEmpty()

    /** Período sem despesas: o cartão de categorias mostra o estado vazio (US2-5). */
    val semDespesas: Boolean get() = categorias.isEmpty()
}

/**
 * Indicadores, gráfico mensal e maiores categorias do período global (FR-006–FR-009), recalculados quando o
 * período ou os lançamentos mudam.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class VisaoGeralViewModel
    @Inject
    constructor(
        private val controlePeriodo: ControlePeriodo,
        private val resumos: ResumoRepository,
    ) : ViewModel() {
        private val tentativa = MutableStateFlow(0)

        val estado: StateFlow<VisaoGeralUiState> =
            tentativa
                .flatMapLatest { indicadores() }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), VisaoGeralUiState())

        private fun indicadores(): Flow<VisaoGeralUiState> =
            controlePeriodo.estado
                .flatMapLatest { ep ->
                    combine(
                        resumos.observarResumo(ep.periodo),
                        resumos.observarGraficoMensal(ep.periodo),
                        resumos.observarDespesasPorCategoria(ep.periodo),
                    ) { resumo, grafico, categorias ->
                        VisaoGeralUiState(
                            carregando = false,
                            periodo = ep.periodo,
                            anos = ep.anos,
                            resumo = resumo,
                            grafico = grafico,
                            categorias = RankingCategorias.rosca(categorias),
                        )
                    }
                }.catch { e ->
                    // Falha ao ler o banco: estado de erro com "Tentar novamente", em vez de derrubar o app.
                    Timber.w(e, "Falha ao carregar a visão geral")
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
