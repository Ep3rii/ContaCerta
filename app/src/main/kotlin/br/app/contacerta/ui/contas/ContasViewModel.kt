package br.app.contacerta.ui.contas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResumoConta
import br.app.contacerta.domain.calc.ResumoPorConta
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.ResumoContasRepository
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
import timber.log.Timber
import javax.inject.Inject

/** Card de uma conta: movimento no período (C1) e saldo atual (S1). */
data class ItemConta(
    val conta: Conta,
    val resumo: ResumoConta,
    val saldo: Money,
)

/** Estado da aba Contas e do movimento por conta (US5-5). */
data class ContasUiState(
    val carregando: Boolean = true,
    val periodo: Periodo = Periodo.TODOS,
    val anos: List<Int> = emptyList(),
    val consolidado: ResumoConta = ResumoConta(""),
    val ativas: List<ItemConta> = emptyList(),
    val arquivadas: List<ItemConta> = emptyList(),
    val erro: Boolean = false,
) {
    /** Soma dos saldos das contas ativas, como no Início. */
    val saldoTotal: Money get() = Money.sum(ativas.map { it.saldo })
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ContasViewModel
    @Inject
    constructor(
        private val cadastros: CadastroRepository,
        private val resumos: ResumoContasRepository,
        private val controlePeriodo: ControlePeriodo,
        private val hoje: Hoje,
        private val navegacao: NavegacaoLista,
    ) : ViewModel() {
        private val tentativa = MutableStateFlow(0)

        val estado: StateFlow<ContasUiState> =
            tentativa
                .flatMapLatest { estadoDaTela() }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ContasUiState())

        private fun estadoDaTela(): Flow<ContasUiState> =
            controlePeriodo.estado
                .flatMapLatest { ep ->
                    combine(cadastros.observarContas(), resumos.observarResumoPorConta(ep.periodo), resumos.observarSaldos(hoje.data())) {
                        contas,
                        porConta,
                        saldos,
                        ->
                        val itens = contas.map { ItemConta(it, porConta[it.id] ?: ResumoConta(it.id), saldos[it.id] ?: it.saldoInicial) }
                        val (arquivadas, ativas) = itens.partition { it.conta.arquivada }
                        ContasUiState(
                            carregando = false,
                            periodo = ep.periodo,
                            anos = ep.anos,
                            consolidado = ResumoPorConta.consolidar(porConta.values),
                            ativas = ativas,
                            arquivadas = arquivadas,
                        )
                    }
                }.catch { e ->
                    Timber.w(e, "Falha ao carregar contas")
                    emit(ContasUiState(carregando = false, erro = true))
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

        /** Grava a ordem manual das contas ativas; as arquivadas ficam depois, na ordem em que já estavam. */
        fun reordenar(ativas: List<Id>) {
            val arquivadas = estado.value.arquivadas.map { it.conta.id }
            viewModelScope.launch { cadastros.reordenarContas(ativas + arquivadas) }
        }

        /** Card tocado: pede à lista de lançamentos para abrir filtrada pela conta (US5-6). */
        fun abrirLancamentosDa(id: Id) {
            navegacao.filtrarPorConta(id)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
