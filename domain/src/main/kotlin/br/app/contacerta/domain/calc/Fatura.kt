package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate

/** Fatura de um cartão de crédito (spec 006, US3): compras de um fechamento ao outro e quanto já foi pago. */
data class Fatura(
    val fechamento: LocalDate,
    val vencimento: LocalDate,
    val compras: List<Lancamento>,
    val total: Money,
    val pago: Money,
    val situacao: SituacaoFatura,
) {
    /** Quanto ainda falta pagar; nunca negativo. */
    val falta: Money get() = Money((total - pago).cents.coerceAtLeast(0))
}
