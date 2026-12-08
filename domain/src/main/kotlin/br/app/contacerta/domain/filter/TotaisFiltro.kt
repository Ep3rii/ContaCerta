package br.app.contacerta.domain.filter

import br.app.contacerta.domain.model.Money

/** Totais do rodapé da lista filtrada (FR-012): entradas, saídas e saldo sem transferências. */
data class TotaisFiltro(
    val quantidade: Int,
    val entradas: Money,
    val saidas: Money,
) {
    /** Entradas − saídas. */
    val saldo: Money get() = entradas - saidas
}
