package br.app.contacerta.ui.inicio

import br.app.contacerta.domain.model.TipoLancamento

/** Destinos alcançados a partir do Início. */
data class AcoesInicio(
    val onNovo: (TipoLancamento) -> Unit = {},
    val onEditar: (String) -> Unit = {},
    val onRelatorios: () -> Unit = {},
    val onRegra: () -> Unit = {},
    val onContas: () -> Unit = {},
    val onVerTodas: () -> Unit = {},
    val onNuvem: () -> Unit = {},
    val onMenu: () -> Unit = {},
    /** Abre as faturas do cartão [String] (o atalho "Pagar fatura"). */
    val onFatura: (String) -> Unit = {},
)
