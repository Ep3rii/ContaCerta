package br.app.contacerta.ui.contas

import br.app.contacerta.domain.calc.Fatura
import br.app.contacerta.domain.calc.ResumoConta
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Money

/** Card de uma conta: movimento no período (C1) e saldo atual (S1). */
data class ItemConta(
    val conta: Conta,
    val resumo: ResumoConta,
    val saldo: Money,
    /** Só no cartão de crédito com dia de fechamento: a fatura que está recebendo compras. */
    val faturaAtual: Fatura? = null,
)
