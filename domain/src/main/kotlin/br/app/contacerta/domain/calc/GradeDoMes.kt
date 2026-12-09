package br.app.contacerta.domain.calc

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Dias de um mês num calendário de domingo a sábado (spec 006, US6). */
object GradeDoMes {
    const val SEMANAS = 6
    private const val DIAS_NA_SEMANA = 7

    /** Sempre 6 semanas, para o calendário não mudar de altura; dias de outros meses vêm `null`. */
    fun semanas(mes: YearMonth): List<List<LocalDate?>> {
        val primeiro = mes.firstDay
        val domingo = primeiro.minus(DatePeriod(days = primeiro.dayOfWeek.isoDayNumber % DIAS_NA_SEMANA))
        return (0 until SEMANAS).map { s ->
            (0 until DIAS_NA_SEMANA).map { d ->
                domingo.plus(DatePeriod(days = s * DIAS_NA_SEMANA + d)).takeIf { it.year == mes.year && it.month == mes.month }
            }
        }
    }
}
