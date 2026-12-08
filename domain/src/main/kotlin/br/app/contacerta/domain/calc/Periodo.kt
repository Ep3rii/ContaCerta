package br.app.contacerta.domain.calc

import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

/**
 * Período global (FR-006, regra P1). [mes] 0 = todos os meses, 1–12; [ano] 0 = todos os anos.
 * Combinações válidas: mês + ano, todos os meses + ano, todos + todos. "Mês de todos os anos" não existe
 * (divergência D4 do protótipo).
 *
 * Com [inicio], o período é a semana que começa nesse domingo ou, com [fim], o
 * intervalo entre as duas datas. [ano] é o do último dia. Crie com [semana] ou [entre].
 */
data class Periodo(
    val mes: Int,
    val ano: Int,
    val inicio: LocalDate? = null,
    val fim: LocalDate? = null,
) {
    init {
        require(if (inicio == null) fim == null else mes == 0 && ano == ultimoDia(inicio, fim).year && (fim == null || fim >= inicio)) {
            "Datas inválidas: mes=$mes ano=$ano inicio=$inicio fim=$fim; use semana() ou entre(inicio, fim)"
        }
        require(mes in 0..MESES_NO_ANO) { "Mês inválido: $mes; esperado de 0 a $MESES_NO_ANO" }
        require(mes == 0 || ano != 0) { "Mês $mes sem ano: esperado um ano diferente de 0" }
    }

    /** Tamanho deste período. */
    val modo: ModoPeriodo
        get() =
            when {
                fim != null -> ModoPeriodo.PERSONALIZADO
                inicio != null -> ModoPeriodo.SEMANA
                ano == 0 -> ModoPeriodo.TUDO
                mes == 0 -> ModoPeriodo.ANO
                else -> ModoPeriodo.MES
            }

    /** `true` se [data] pertence ao período. */
    fun contem(data: LocalDate): Boolean = intervalo()?.let { data in it } ?: true

    /** Intervalo fechado de datas do período, ou `null` para todos os meses de todos os anos. */
    fun intervalo(): ClosedRange<LocalDate>? =
        when {
            inicio != null -> inicio..ultimoDia(inicio, fim)
            ano == 0 -> null
            mes == 0 -> LocalDate(ano, 1, 1)..LocalDate(ano, MESES_NO_ANO, ULTIMO_DIA_DEZEMBRO)
            else -> YearMonth(ano, mes).let { it.firstDay..it.lastDay }
        }

    /**
     * Rótulo do período: "Março de 2026", "Todos os meses de 2026" ou "Todo o período".
     * Semanas e datas escolhidas: "6 a 12 de dezembro de 2026" ou, entre dois meses, "27/12/2026 a 02/01/2027".
     */
    fun rotulo(): String {
        if (inicio != null) return rotuloDatas(inicio, ultimoDia(inicio, fim))
        if (mes == 0 && ano == 0) return "Todo o período"
        val m = if (mes == 0) "Todos os meses" else MESES[mes - 1]
        val a = if (ano == 0) "todos os anos" else ano.toString()
        return "$m de $a"
    }

    companion object {
        private const val MESES_NO_ANO = 12
        private const val ULTIMO_DIA_DEZEMBRO = 31
        private const val DIAS_NA_SEMANA = 7
        val TODOS = Periodo(0, 0)

        /** Semana de domingo a sábado que contém [data]. */
        fun semana(data: LocalDate): Periodo {
            val domingo = data.minus(DatePeriod(days = data.dayOfWeek.isoDayNumber % DIAS_NA_SEMANA))
            return Periodo(0, ultimoDia(domingo, null).year, domingo)
        }

        /** Datas escolhidas, de [inicio] a [fim], incluindo as duas. */
        fun entre(
            inicio: LocalDate,
            fim: LocalDate,
        ): Periodo = Periodo(0, fim.year, inicio, fim)

        private fun ultimoDia(
            inicio: LocalDate,
            fim: LocalDate?,
        ) = fim ?: inicio.plus(DatePeriod(days = DIAS_NA_SEMANA - 1))

        private fun rotuloDatas(
            inicio: LocalDate,
            fim: LocalDate,
        ): String =
            if (inicio.year == fim.year && inicio.month == fim.month) {
                val dias = if (inicio == fim) "${fim.day}" else "${inicio.day} a ${fim.day}"
                "$dias de ${MESES[fim.month.number - 1].lowercase()} de ${fim.year}"
            } else {
                "${DataBr.formatar(inicio)} a ${DataBr.formatar(fim)}"
            }

        val MESES =
            listOf(
                "Janeiro",
                "Fevereiro",
                "Março",
                "Abril",
                "Maio",
                "Junho",
                "Julho",
                "Agosto",
                "Setembro",
                "Outubro",
                "Novembro",
                "Dezembro",
            )
    }
}
