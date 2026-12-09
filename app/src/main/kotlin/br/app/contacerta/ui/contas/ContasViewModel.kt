package br.app.contacerta.ui.contas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.data.log.RegistroDeEventos
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.FaturasDoCartao
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.domain.calc.ResumoConta
import br.app.contacerta.domain.calc.ResumoPorConta
import br.app.contacerta.domain.calc.SituacaoFatura
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.LancamentoRepository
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
import kotlinx.datetime.LocalDate
import javax.inject.Inject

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
        private val lancamentos: LancamentoRepository,
    ) : ViewModel() {
        private val tentativa = MutableStateFlow(0)

        val estado: StateFlow<ContasUiState> =
            tentativa
                .flatMapLatest { estadoDaTela() }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ContasUiState())

        private fun estadoDaTela(): Flow<ContasUiState> =
            controlePeriodo.estado
                .flatMapLatest { ep ->
                    combine(
                        cadastros.observarContas(),
                        resumos.observarResumoPorConta(ep.periodo),
                        resumos.observarSaldos(hoje.data()),
                        lancamentos.observarTodos(),
                    ) { contas, porConta, saldos, todos ->
                        val itens =
                            contas.map {
                                val fatura =
                                    FaturasDoCartao.calcular(it, todos, hoje.data()).firstOrNull { f ->
                                        f.situacao !=
                                            SituacaoFatura.FUTURA
                                    }
                                ItemConta(it, porConta[it.id] ?: ResumoConta(it.id), saldos[it.id] ?: it.saldoInicial, fatura)
                            }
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
                    RegistroDeEventos.aviso("falha_carregar_contas", e)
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
