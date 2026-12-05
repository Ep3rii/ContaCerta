package br.app.contacerta.ui.contas

import br.app.contacerta.domain.model.Id
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pedido de abrir a lista de lançamentos já filtrada por uma conta (US5-6). A aba Contas registra o pedido e
 * navega; a lista aplica o filtro e marca o pedido como atendido.
 */
@Singleton
class NavegacaoLista
    @Inject
    constructor() {
        private val pendente = MutableStateFlow<Id?>(null)

        /** Conta cujo filtro ainda não foi aplicado na lista. */
        val contaPendente: StateFlow<Id?> = pendente

        /** Pede para a lista mostrar só os lançamentos da conta [id]. */
        fun filtrarPorConta(id: Id) {
            pendente.value = id
        }

        /** A lista aplicou o filtro. */
        fun atendido() {
            pendente.value = null
        }
    }
