package br.app.contacerta.ui.faturas

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.FaturasDoCartao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.LancamentoRepository
import br.app.contacerta.ui.navigation.RotaFaturas
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Faturas do cartão escolhido na tela Contas (spec 006, US3). */
@HiltViewModel
class FaturasViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        cadastros: CadastroRepository,
        lancamentos: LancamentoRepository,
        hoje: Hoje,
    ) : ViewModel() {
        private val cartaoId: Id = requireNotNull(savedStateHandle[RotaFaturas.ARG_ID]) { "Faturas sem cartão: esperado o id na rota" }

        val estado: StateFlow<FaturasUiState> =
            combine(cadastros.observarContas(), lancamentos.observarTodos()) { contas, todos ->
                val cartao = contas.firstOrNull { it.id == cartaoId }
                FaturasUiState(false, cartao, cartao?.let { FaturasDoCartao.calcular(it, todos, hoje.data()) }.orEmpty())
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), FaturasUiState())

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
