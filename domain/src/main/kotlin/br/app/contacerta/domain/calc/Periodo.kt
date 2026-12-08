package br.app.contacerta.domain.calc

import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

/** Tamanho do período escolhido nos relatórios (spec 003). */
enum class ModoPeriodo { SEMANA, MES, ANO, TUDO }

/**
 * Período global (FR-006, regra P1). [mes] 0 = todos os meses, 1–12; [ano] 0 = todos os anos.
 * Combinações válidas: mês + ano, todos os meses + ano, todos + todos. "Mês de todos os anos" não existe
 * (divergência D4 do protótipo).
 *
 * Com [inicio], o período é a semana que começa nesse domingo, e [ano] é o do último dia dela: crie com [semana].
 */
data class Periodo(
    val mes: Int,
    val ano: Int,
    val inicio: LocalDate? = null,
) {
    init {
        require(inicio == null || (mes == 0 && ano == ultimoDia(inicio).year)) { "semana inválida: $inicio" }
        require(mes in 0..MESES_NO_ANO) { "mês inválido: $mes" }
        require(mes == 0 || ano != 0) { "mês específico exige um ano" }
    }

    /** Tamanho deste período. */
    val modo: ModoPeriodo
        get() =
            when {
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
            inicio != null -> inicio..ultimoDia(inicio)
            ano == 0 -> null
            mes == 0 -> LocalDate(ano, 1, 1)..LocalDate(ano, MESES_NO_ANO, ULTIMO_DIA_DEZEMBRO)
            else -> YearMonth(ano, mes).let { it.firstDay..it.lastDay }
        }

    /**
     * Rótulo igual ao do protótipo: "Março de 2026", "Todos os meses de 2026", "Todos os meses de todos os anos".
     * A semana é "6 a 12 de dezembro de 2026" ou, entre dois meses, "27/12/2026 a 02/01/2027".
     */
    fun rotulo(): String {
        if (inicio != null) return rotuloDatas(inicio, ultimoDia(inicio))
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
            return Periodo(0, ultimoDia(domingo).year, domingo)
        }

        private fun ultimoDia(inicio: LocalDate) = inicio.plus(DatePeriod(days = DIAS_NA_SEMANA - 1))

        private fun rotuloDatas(
            inicio: LocalDate,
            fim: LocalDate,
        ): String =
            if (inicio.year == fim.year && inicio.month == fim.month) {
                "${inicio.day} a ${fim.day} de ${MESES[fim.month.number - 1].lowercase()} de ${fim.year}"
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

/** Regras de seleção do período global (P1). */
object SeletorPeriodo {
    /** Escolher um mês com ano "Todos" seleciona o ano mais recente com dados (ou [anoAtual], sem dados). */
    fun escolherMes(
        atual: Periodo,
        mes: Int,
        anosComDados: List<Int>,
        anoAtual: Int,
    ): Periodo =
        when {
            mes == 0 -> Periodo(0, atual.ano)
            atual.ano == 0 -> Periodo(mes, anosComDados.maxOrNull() ?: anoAtual)
            else -> Periodo(mes, atual.ano)
        }

    /** Ano "Todos" zera o mês. */
    fun escolherAno(
        atual: Periodo,
        ano: Int,
    ): Periodo = if (ano == 0) Periodo.TODOS else Periodo(atual.mes, ano)

    /**
     * Troca o tamanho do período, mantendo o ano escolhido; o que faltar vem de [hoje]. A semana é a atual ou, se
     * [atual] não inclui hoje, a primeira dele. Ao sair da semana, fica o mês (ou o ano) em que ela estava.
     */
    fun comModo(
        atual: Periodo,
        modo: ModoPeriodo,
        hoje: LocalDate,
    ): Periodo {
        val datas = atual.intervalo()
        val referencia = if (datas == null || hoje in datas) hoje else datas.start
        val mes = if (atual.modo == ModoPeriodo.SEMANA) referencia.month.number else hoje.month.number
        return when (modo) {
            atual.modo -> atual
            ModoPeriodo.SEMANA -> Periodo.semana(referencia)
            ModoPeriodo.MES -> Periodo(mes, referencia.year)
            ModoPeriodo.ANO -> Periodo(0, referencia.year)
            ModoPeriodo.TUDO -> Periodo.TODOS
        }
    }

    /** Período [passos] semanas, meses ou anos depois (ou antes, se negativo). "Tudo" não se move. */
    fun mover(
        atual: Periodo,
        passos: Int,
    ): Periodo {
        val novo =
            when (atual.modo) {
                ModoPeriodo.TUDO -> return atual
                ModoPeriodo.SEMANA -> Periodo.semana((atual.inicio ?: return atual).plus(passos, DateTimeUnit.WEEK))
                ModoPeriodo.ANO -> Periodo(0, (atual.ano + passos).coerceAtLeast(0))
                ModoPeriodo.MES -> {
                    val meses = atual.ano * Periodo.MESES.size + atual.mes - 1 + passos
                    Periodo(Math.floorMod(meses, Periodo.MESES.size) + 1, Math.floorDiv(meses, Periodo.MESES.size).coerceAtLeast(1))
                }
            }
        return if (novo.ano in ANOS) novo else atual
    }

    private val ANOS = 1900..2200

    /** Converte valores salvos (que podem estar inválidos) num período válido. */
    fun sanear(
        mes: Int,
        ano: Int,
        anosComDados: List<Int>,
        anoAtual: Int,
        inicio: LocalDate? = null,
    ): Periodo {
        if (inicio != null) return Periodo.semana(inicio)
        val m = if (mes in 0..Periodo.MESES.size) mes else 0
        return escolherMes(Periodo(0, ano.coerceAtLeast(0)), m, anosComDados, anoAtual)
    }

    /** Anos que têm lançamentos, do mais recente para o mais antigo. */
    fun anosDisponiveis(datas: Iterable<LocalDate>): List<Int> = datas.map { it.year }.distinct().sortedDescending()
}
