package br.app.contacerta.ui.faturas

import br.app.contacerta.domain.calc.Fatura
import br.app.contacerta.domain.model.Conta

/** Estado da tela de faturas de um cartão. */
data class FaturasUiState(
    val carregando: Boolean = true,
    val cartao: Conta? = null,
    val faturas: List<Fatura> = emptyList(),
)
