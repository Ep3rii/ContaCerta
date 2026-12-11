package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate

/** Um dos maiores lançamentos de saída do período, já com os nomes da categoria e da conta. */
data class MaiorGasto(
    val data: LocalDate,
    val descricao: String,
    val categoria: String,
    val conta: String,
    val valor: Money,
)
