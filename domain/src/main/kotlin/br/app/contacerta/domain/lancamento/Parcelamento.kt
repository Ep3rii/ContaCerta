package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Regras das compras parceladas (spec 006, US2): cada parcela no seu mês, com o total digitado dividido. */
object Parcelamento {
    /** Quantidade aceita de parcelas. */
    val QUANTIDADES = 2..72

    /** Divide [total] em [parcelas] valores; os centavos que sobram vão para a primeira. */
    fun dividir(
        total: Money,
        parcelas: Int,
    ): List<Money> {
        val base = total.cents / parcelas
        val sobra = total.cents - base * parcelas
        return List(parcelas) { i -> Money(if (i == 0) base + sobra else base) }
    }

    /** Data de cada parcela: a primeira em [primeira], as outras um mês depois da anterior; dia 31 vira o último do mês. */
    fun datas(
        primeira: LocalDate,
        parcelas: Int,
    ): List<LocalDate> = List(parcelas) { primeira.plus(DatePeriod(months = it)) }

    /** Parcelas atingidas por uma edição ou exclusão de [atual] com o [escopo]. */
    fun alvos(
        todas: List<Lancamento>,
        atual: Lancamento,
        escopo: EscopoParcela,
    ): List<Lancamento> =
        when (escopo) {
            EscopoParcela.SO_ESTA -> listOf(atual)
            EscopoParcela.PROXIMAS -> todas.filter { (it.parcela ?: 0) >= (atual.parcela ?: 0) }
            EscopoParcela.TODAS -> todas
        }.sortedBy { it.parcela }

    /** Quantidade digitada, se for válida. */
    fun quantidade(texto: String): Int? = texto.trim().toIntOrNull()?.takeIf { it in QUANTIDADES }
}
