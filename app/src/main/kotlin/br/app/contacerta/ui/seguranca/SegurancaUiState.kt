package br.app.contacerta.ui.seguranca

import br.app.contacerta.domain.model.Preferencias

/** Estado da tela sem ViewModel (screenshots). */
data class SegurancaUiState(
    val prefs: Preferencias,
    val autenticacaoDisponivel: Boolean,
)
