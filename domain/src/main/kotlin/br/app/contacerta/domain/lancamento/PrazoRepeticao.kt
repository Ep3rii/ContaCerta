package br.app.contacerta.domain.lancamento

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import kotlinx.datetime.plus

/**
 * Prazo de uma repetição mensal (spec 014, US1): "por N meses", contando o mês do lançamento. Guardado como data
 * ([ate]), o último dia em que ainda pode haver uma ocorrência.
 */
object PrazoRepeticao {
    const val MESES_MAXIMOS = 120

    /** O que a pessoa digitou no campo "Por quantos meses". */
    sealed interface Leitura {
        data object SemFim : Leitura

        data class Meses(
            val quantidade: Int,
        ) : Leitura

        data object Invalido : Leitura
    }

    /** Vazio é sem fim; de 1 a [MESES_MAXIMOS] é o prazo; o resto é inválido. */
    fun ler(texto: String): Leitura {
        val limpo = texto.trim()
        if (limpo.isEmpty()) return Leitura.SemFim
        val meses = limpo.toIntOrNull()?.takeIf { it in 1..MESES_MAXIMOS } ?: return Leitura.Invalido
        return Leitura.Meses(meses)
    }

    /** Último dia do mês em que termina um prazo de [meses] começando em [inicio]. */
    fun ate(
        inicio: LocalDate,
        meses: Int,
    ): LocalDate {
        val ultimo = YearMonth(inicio.year, inicio.month).plus(meses - 1, DateTimeUnit.MONTH)
        return LocalDate(ultimo.year, ultimo.month, ultimo.numberOfDays)
    }

    /** Meses que ainda faltam a partir de [data], contando o mês dela (o que o formulário mostra ao editar). */
    fun mesesRestantes(
        data: LocalDate,
        ate: LocalDate,
    ): Int = (ate.year - data.year) * MESES_NO_ANO + (ate.month.number - data.month.number) + 1

    private const val MESES_NO_ANO = 12
}
