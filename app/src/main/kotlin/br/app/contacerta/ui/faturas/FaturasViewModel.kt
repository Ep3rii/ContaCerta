package br.app.contacerta.ui.faturas

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.Fatura
import br.app.contacerta.domain.calc.FaturasDoCartao
import br.app.contacerta.domain.lancamento.ContextoCadastros
import br.app.contacerta.domain.lancamento.PagarFatura
import br.app.contacerta.domain.lancamento.ResultadoSalvar
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.regra.GarantirGrupos
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.LancamentoRepository
import br.app.contacerta.ui.navigation.RotaFaturas
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Faturas do cartão escolhido na tela Contas e o pagamento delas (spec 006, US3). */
@HiltViewModel
class FaturasViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val cadastros: CadastroRepository,
        lancamentos: LancamentoRepository,
        private val pagarFatura: PagarFatura,
        private val garantirGrupos: GarantirGrupos,
        private val hoje: Hoje,
    ) : ViewModel() {
        private val cartaoId: Id = requireNotNull(savedStateHandle[RotaFaturas.ARG_ID]) { "Faturas sem cartão: esperado o id na rota" }
        private val pagamento = MutableStateFlow(FaturasUiState())
        private val _pagos = Channel<Unit>(Channel.BUFFERED)

        /** Um aviso a cada pagamento registrado. */
        val pagos = _pagos.receiveAsFlow()

        val estado: StateFlow<FaturasUiState> =
            combine(cadastros.observarContas(), lancamentos.observarTodos(), pagamento) { contas, todos, p ->
                val cartao = contas.firstOrNull { it.id == cartaoId }
                FaturasUiState(
                    carregando = false,
                    cartao = cartao,
                    faturas = cartao?.let { FaturasDoCartao.calcular(it, todos, hoje.data()) }.orEmpty(),
                    origens = contas.filter { !it.arquivada && it.tipo != TipoConta.CARTAO_CREDITO },
                    pagando = p.pagando,
                    falhaPagamento = p.falhaPagamento,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), FaturasUiState())

        fun pedirPagamento(fatura: Fatura): Unit = pagamento.update { it.copy(pagando = fatura, falhaPagamento = false) }

        fun cancelarPagamento(): Unit = pagamento.update { it.copy(pagando = null) }

        /** Paga [valor] da fatura aberta na janela, tirando o dinheiro de [origemId]. */
        fun pagar(
            origemId: Id,
            valor: Money,
        ) {
            val fatura = pagamento.value.pagando ?: return
            val cartao = estado.value.cartao ?: return
            viewModelScope.launch {
                val grupos = garantirGrupos()
                val contexto =
                    ContextoCadastros(
                        cadastros.observarContas().first(),
                        cadastros.observarCategorias().first(),
                        cadastros.observarSubcategorias().first(),
                    )
                val r = pagarFatura(cartao, fatura, origemId, valor, hoje.data(), contexto, grupos)
                if (r == ResultadoSalvar.Sucesso) {
                    pagamento.value = FaturasUiState()
                    _pagos.send(Unit)
                } else {
                    pagamento.update { it.copy(falhaPagamento = true) }
                }
            }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
