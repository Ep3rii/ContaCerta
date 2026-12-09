package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate

/** Receitas e despesas de um dia, sem transferências (regra R2). */
data class TotalDia(
    val data: LocalDate,
    val receitas: Money,
    val despesas: Money,
)
