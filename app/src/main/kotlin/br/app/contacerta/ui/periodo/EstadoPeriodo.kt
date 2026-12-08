package br.app.contacerta.ui.periodo

import br.app.contacerta.domain.calc.Periodo

/** Período global e anos disponíveis, para o seletor. */
data class EstadoPeriodo(
    val periodo: Periodo,
    val anos: List<Int>,
)
