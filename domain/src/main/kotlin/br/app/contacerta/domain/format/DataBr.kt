package br.app.contacerta.domain.format

import br.app.contacerta.domain.calc.Periodo
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus

/** Datas de calendário (sem hora nem fuso) no padrão pt-BR (FR-005, contracts/file-formats.md). */
object DataBr {
    private val regexDmy = Regex("""^(\d{1,2})[/-](\d{1,2})[/-](\d{2}|\d{4})$""")
    private val regexYmd = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""")
    private const val PIVO_SECULO = 70
    private const val SECULO_20 = 1900
    private const val SECULO_21 = 2000
    private const val SERIAL_BUG_1900 = 60
    private val baseExcel = LocalDate(1899, 12, 30)
    private val baseExcelAntesDoBug = LocalDate(1899, 12, 31)

    private val DIAS_DA_SEMANA = listOf("Segunda-feira", "Terça-feira", "Quarta-feira", "Quinta-feira", "Sexta-feira", "Sábado", "Domingo")

    /** "Quinta-feira". */
    fun diaDaSemana(data: LocalDate): String = DIAS_DA_SEMANA[data.dayOfWeek.isoDayNumber - 1]

    /** "Quinta-feira, 11 de dezembro", para o topo do Início (spec 015). */
    fun porExtenso(data: LocalDate): String = "${diaDaSemana(data)}, ${data.day} de ${Periodo.MESES[data.month.number - 1].lowercase()}"

    /** `dd/mm/aaaa`. */
    fun formatar(data: LocalDate): String = "%02d/%02d/%04d".format(data.day, data.month.ordinal + 1, data.year)

    /**
     * Interpreta `dd/mm/aaaa`, `dd-mm-aa`, `d/m/aaaa` e `aaaa-mm-dd`. Ano com dois dígitos: 00–69 → 20xx,
     * 70–99 → 19xx. Datas inexistentes (ex.: 31/02) retornam `null`.
     */
    fun interpretar(texto: String): LocalDate? {
        val s = texto.trim()
        regexYmd.matchEntire(s)?.let { m ->
            val (a, mes, d) = m.destructured
            return criar(a.toInt(), mes.toInt(), d.toInt())
        }
        regexDmy.matchEntire(s)?.let { m ->
            val (d, mes, a) = m.destructured
            return criar(anoCompleto(a), mes.toInt(), d.toInt())
        }
        return null
    }

    private fun anoCompleto(digitos: String): Int {
        val ano = digitos.toInt()
        return when {
            digitos.length > 2 -> ano
            ano < PIVO_SECULO -> SECULO_21 + ano
            else -> SECULO_20 + ano
        }
    }

    /** Data serial do Excel (sistema 1900, incluindo o falso 29/02/1900 = serial 60, que vira `null`). */
    fun deSerialExcel(serial: Double): LocalDate? {
        val dias = kotlin.math.floor(serial).toLong()
        return when {
            dias < 1 -> null
            dias < SERIAL_BUG_1900 -> baseExcelAntesDoBug.plus(DatePeriod(days = dias.toInt()))
            dias == SERIAL_BUG_1900.toLong() -> null
            else -> baseExcel.plus(DatePeriod(days = dias.toInt()))
        }
    }

    private fun criar(
        ano: Int,
        mes: Int,
        dia: Int,
    ): LocalDate? = runCatching { LocalDate(ano, mes, dia) }.getOrNull()
}
