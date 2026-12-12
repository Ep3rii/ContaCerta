package br.app.contacerta.domain.calc

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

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
     * [atual] não inclui hoje, a primeira dele. Ao sair da semana ou das datas escolhidas, fica o mês (ou o ano) em que elas estavam.
     */
    fun comModo(
        atual: Periodo,
        modo: ModoPeriodo,
        hoje: LocalDate,
    ): Periodo {
        val datas = atual.intervalo()
        val referencia = if (datas == null || hoje in datas) hoje else datas.start
        val mes = if (atual.inicio != null) referencia.month.number else hoje.month.number
        return when (modo) {
            atual.modo -> atual
            ModoPeriodo.SEMANA -> Periodo.semana(referencia)
            ModoPeriodo.MES -> Periodo(mes, referencia.year)
            ModoPeriodo.ANO -> Periodo(0, referencia.year)
            ModoPeriodo.TUDO -> Periodo.TODOS
            ModoPeriodo.PERSONALIZADO -> (datas ?: mesDe(hoje)).let { Periodo.entre(it.start, it.endInclusive) }
        }
    }

    /**
     * Período [passos] semanas, meses ou anos depois (ou antes, se negativo). Datas escolhidas andam a própria duração.
     * "Tudo" não se move.
     */
    fun mover(
        atual: Periodo,
        passos: Int,
    ): Periodo {
        val novo =
            when (atual.modo) {
                ModoPeriodo.TUDO -> return atual
                ModoPeriodo.SEMANA, ModoPeriodo.PERSONALIZADO -> moverDatas(atual, passos)
                ModoPeriodo.ANO -> Periodo(0, (atual.ano + passos).coerceAtLeast(0))
                ModoPeriodo.MES -> {
                    val meses = atual.ano * Periodo.MESES.size + atual.mes - 1 + passos
                    Periodo(Math.floorMod(meses, Periodo.MESES.size) + 1, Math.floorDiv(meses, Periodo.MESES.size).coerceAtLeast(1))
                }
            }
        return if (novo.ano in ANOS) novo else atual
    }

    private fun mesDe(data: LocalDate): ClosedRange<LocalDate> = YearMonth(data.year, data.month).let { it.firstDay..it.lastDay }

    /** Período do mesmo tamanho imediatamente antes (spec 014, comparação dos relatórios); "Tudo" não tem anterior. */
    fun anterior(atual: Periodo): Periodo? = if (atual.modo == ModoPeriodo.TUDO) null else mover(atual, -1)

    private fun moverDatas(
        atual: Periodo,
        passos: Int,
    ): Periodo {
        val datas = atual.intervalo() ?: return atual
        val salto = DatePeriod(days = passos * (datas.start.daysUntil(datas.endInclusive) + 1))
        return atual.fim?.let { Periodo.entre(datas.start.plus(salto), it.plus(salto)) } ?: Periodo.semana(datas.start.plus(salto))
    }

    private val ANOS = 1900..2200

    /** Converte valores salvos (que podem estar inválidos) num período válido. */
    fun sanear(
        mes: Int,
        ano: Int,
        anosComDados: List<Int>,
        anoAtual: Int,
        inicio: LocalDate? = null,
        fim: LocalDate? = null,
    ): Periodo {
        if (inicio != null) return if (fim != null && fim >= inicio) Periodo.entre(inicio, fim) else Periodo.semana(inicio)
        val m = if (mes in 0..Periodo.MESES.size) mes else 0
        return escolherMes(Periodo(0, ano.coerceAtLeast(0)), m, anosComDados, anoAtual)
    }

    /**
     * Mês que o Início mostra (spec 019, O3): o do período global quando ele é um mês; senão (semana, ano, tudo ou
     * datas), o mês de [hoje].
     */
    fun mesDoInicio(
        global: Periodo,
        hoje: LocalDate,
    ): Periodo = if (global.modo == ModoPeriodo.MES) global else Periodo(hoje.month.number, hoje.year)

    /** Anos que têm lançamentos, do mais recente para o mais antigo. */
    fun anosDisponiveis(datas: Iterable<LocalDate>): List<Int> = datas.map { it.year }.distinct().sortedDescending()
}
