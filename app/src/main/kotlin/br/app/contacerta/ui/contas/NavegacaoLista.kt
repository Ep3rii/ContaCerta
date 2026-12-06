package br.app.contacerta.ui.contas

import br.app.contacerta.domain.model.Id
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pedidos para a aba Lançamentos vindos de outras abas: abrir a lista já filtrada por uma conta (US5-6) ou
 * abrir o menu "Exportar" (aba Mais). A aba Contas registra o pedido e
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

        private val exportacao = MutableStateFlow(false)

        /** `true` quando o menu "Exportar" da lista deve abrir sozinho (pedido vindo da aba Mais — FR-038). */
        val exportacaoPendente: StateFlow<Boolean> = exportacao

        /** Pede para a lista abrir o menu "Exportar". */
        fun pedirExportacao() {
            exportacao.value = true
        }

        /** O menu foi aberto. */
        fun exportacaoAtendida() {
            exportacao.value = false
        }
    }
