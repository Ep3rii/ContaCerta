package br.app.contacerta.ui.contas

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pedido para a aba Lançamentos vindo do menu ≡: abrir o menu "Exportar". O extrato de uma conta tem rota própria, com o
 * id da conta (spec 019).
 */
@Singleton
class NavegacaoLista
    @Inject
    constructor() {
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
