package br.app.contacerta.domain.calc

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minus
import kotlinx.datetime.minusMonth
import kotlinx.datetime.plus

/** Períodos comuns para escolher as datas com um toque (spec 020). Os que terminam hoje incluem o dia de hoje. */
enum class AtalhoDeDatas {
    ULTIMOS_7_DIAS,
    ULTIMOS_30_DIAS,
    MES_PASSADO,
    ULTIMOS_3_MESES,
    ESTE_ANO,
    ;

    /** Datas do atalho, contando a partir de [hoje]. */
    fun intervalo(hoje: LocalDate): ClosedRange<LocalDate> =
        when (this) {
            ULTIMOS_7_DIAS -> hoje.minus(DatePeriod(days = SETE - 1))..hoje
            ULTIMOS_30_DIAS -> hoje.minus(DatePeriod(days = TRINTA - 1))..hoje
            MES_PASSADO -> YearMonth(hoje.year, hoje.month).minusMonth().let { it.firstDay..it.lastDay }
            ULTIMOS_3_MESES -> hoje.minus(DatePeriod(months = TRES)).plus(DatePeriod(days = 1))..hoje
            ESTE_ANO -> LocalDate(hoje.year, 1, 1)..hoje
        }

    private companion object {
        const val SETE = 7
        const val TRINTA = 30
        const val TRES = 3
    }
}
