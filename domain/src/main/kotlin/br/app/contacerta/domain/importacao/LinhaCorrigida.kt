package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate

/** Data e valor informados pela pessoa para uma [LinhaComProblema] (spec 011); [valor] é sempre positivo. */
data class LinhaCorrigida(
    val data: LocalDate,
    val valor: Money,
    val saida: Boolean,
)
