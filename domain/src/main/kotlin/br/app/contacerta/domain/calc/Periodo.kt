package br.app.contacerta.domain.calc

import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number

/** Tamanho do período escolhido nos relatórios (spec 003). */
enum class ModoPeriodo { MES, ANO, TUDO }

/**
 * Período global (FR-006, regra P1). [mes] 0 = todos os meses, 1–12; [ano] 0 = todos os anos.
 * Combinações válidas: mês + ano, todos os meses + ano, todos + todos. "Mês de todos os anos" não existe
 * (divergência D4 do protótipo).
 */
data class Periodo(
    val mes: Int,
    val ano: Int,
) {
    init {
        require(mes in 0..MESES_NO_ANO) { "mês inválido: $mes" }
        require(mes == 0 || ano != 0) { "mês específico exige um ano" }
    }

    /** Tamanho deste período. */
    val modo: ModoPeriodo
        get() =
            when {
                ano == 0 -> ModoPeriodo.TUDO
                mes == 0 -> ModoPeriodo.ANO
                else -> ModoPeriodo.MES
            }

    /** `true` se [data] pertence ao período. */
    fun contem(data: LocalDate): Boolean = (ano == 0 || data.year == ano) && (mes == 0 || data.month.number == mes)

    /** Intervalo fechado de datas do período, ou `null` para todos os meses de todos os anos. */
    fun intervalo(): ClosedRange<LocalDate>? =
        when {
            ano == 0 -> null
            mes == 0 -> LocalDate(ano, 1, 1)..LocalDate(ano, MESES_NO_ANO, ULTIMO_DIA_DEZEMBRO)
            else -> YearMonth(ano, mes).let { it.firstDay..it.lastDay }
        }

    /** Rótulo igual ao do protótipo: "Março de 2026", "Todos os meses de 2026", "Todos os meses de todos os anos". */
    fun rotulo(): String {
        val m = if (mes == 0) "Todos os meses" else MESES[mes - 1]
        val a = if (ano == 0) "todos os anos" else ano.toString()
        return "$m de $a"
    }

    companion object {
        private const val MESES_NO_ANO = 12
        private const val ULTIMO_DIA_DEZEMBRO = 31
        val TODOS = Periodo(0, 0)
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

    /** Troca o tamanho do período, mantendo o ano escolhido; o que faltar vem de [hoje]. */
    fun comModo(
        atual: Periodo,
        modo: ModoPeriodo,
        hoje: LocalDate,
    ): Periodo {
        val ano = if (atual.ano == 0) hoje.year else atual.ano
        return when (modo) {
            atual.modo -> atual
            ModoPeriodo.MES -> Periodo(hoje.month.number, ano)
            ModoPeriodo.ANO -> Periodo(0, ano)
            ModoPeriodo.TUDO -> Periodo.TODOS
        }
    }

    /** Período [passos] meses ou anos depois (ou antes, se negativo). "Tudo" não se move. */
    fun mover(
        atual: Periodo,
        passos: Int,
    ): Periodo {
        val novo =
            when (atual.modo) {
                ModoPeriodo.TUDO -> return atual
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
    ): Periodo {
        val m = if (mes in 0..Periodo.MESES.size) mes else 0
        return escolherMes(Periodo(0, ano.coerceAtLeast(0)), m, anosComDados, anoAtual)
    }

    /** Anos que têm lançamentos, do mais recente para o mais antigo. */
    fun anosDisponiveis(datas: Iterable<LocalDate>): List<Int> = datas.map { it.year }.distinct().sortedDescending()
}
