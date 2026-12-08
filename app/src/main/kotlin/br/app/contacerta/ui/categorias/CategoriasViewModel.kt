package br.app.contacerta.ui.categorias

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.domain.calc.Alerta
import br.app.contacerta.domain.calc.Alertas
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Regra503020
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.ConfigRepository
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

/** Estado da aba 50/30/20 (US6): regra 50/30/20, alertas e despesas por categoria. */
data class CategoriasUiState(
    val carregando: Boolean = true,
    val periodo: Periodo = Periodo.TODOS,
    val anos: List<Int> = emptyList(),
    val regra: ResultadoRegra = ResultadoRegra(Money.ZERO, emptyList()),
    val alertas: List<Alerta> = emptyList(),
    val despesas: List<TotalCategoria> = emptyList(),
    val erro: Boolean = false,
) {
    /** Total das despesas por categoria (base dos percentuais do ranking). */
    val totalDespesas: Money get() = Money.sum(despesas.map { it.valor })
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CategoriasViewModel
    @Inject
    constructor(
        private val resumos: ResumoRepository,
        private val cadastros: CadastroRepository,
        private val config: ConfigRepository,
        private val controlePeriodo: ControlePeriodo,
    ) : ViewModel() {
        private val tentativa = MutableStateFlow(0)

        val estado: StateFlow<CategoriasUiState> =
            tentativa
                .flatMapLatest { estadoDaTela() }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CategoriasUiState())

        private fun estadoDaTela(): Flow<CategoriasUiState> =
            controlePeriodo.estado
                .flatMapLatest { ep ->
                    combine(
                        resumos.observarResumo(ep.periodo),
                        resumos.observarDespesasPorGrupo(ep.periodo),
                        resumos.observarDespesasPorCategoria(ep.periodo),
                        cadastros.observarGrupos(),
                        config.observar(),
                    ) { resumo, porGrupo, porCategoria, grupos, metas ->
                        val regra = Regra503020.calcular(resumo.receitas, porGrupo, grupos, metas)
                        CategoriasUiState(
                            carregando = false,
                            periodo = ep.periodo,
                            anos = ep.anos,
                            regra = regra,
                            alertas = Alertas.gerar(resumo, regra, porCategoria),
                            despesas = porCategoria,
                        )
                    }
                }.catch { e ->
                    Timber.w(e, "Falha ao carregar a regra 50/30/20")
                    emit(CategoriasUiState(carregando = false, erro = true))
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
