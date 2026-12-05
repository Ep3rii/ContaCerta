package br.app.contacerta.domain.model

/**
 * Valor monetário em centavos de real (Princípio II: nunca ponto flutuante).
 *
 * Operações aritméticas usam [Math.addExact]/[Math.subtractExact] e lançam [ArithmeticException]
 * em caso de estouro, em vez de produzir um valor errado.
 */
@JvmInline
value class Money(
    val cents: Long,
) : Comparable<Money> {
    /** Soma em centavos; lança [ArithmeticException] em estouro. */
    operator fun plus(other: Money): Money = Money(Math.addExact(cents, other.cents))

    /** Subtração em centavos; lança [ArithmeticException] em estouro. */
    operator fun minus(other: Money): Money = Money(Math.subtractExact(cents, other.cents))

    /** Valor com sinal invertido; lança [ArithmeticException] para `Long.MIN_VALUE`. */
    operator fun unaryMinus(): Money = Money(Math.negateExact(cents))

    /** Compara pelos centavos. */
    override fun compareTo(other: Money): Int = cents.compareTo(other.cents)

    /** Valor absoluto. */
    fun abs(): Money = if (cents < 0) -this else this

    /** `true` se o valor for exatamente zero. */
    val isZero: Boolean get() = cents == 0L

    /** `true` se o valor for maior que zero. */
    val isPositive: Boolean get() = cents > 0L

    /** `true` se o valor for menor que zero. */
    val isNegative: Boolean get() = cents < 0L

    companion object {
        /** R$ 0,00. */
        val ZERO = Money(0)

        /** Maior valor aceito em um lançamento: R$ 999.999.999,99 (data-model.md › Lançamento). */
        const val MAX_LANCAMENTO_CENTS: Long = 99_999_999_999L

        /** Soma uma coleção de valores. */
        fun sum(values: Iterable<Money>): Money = values.fold(ZERO) { acc, m -> acc + m }
    }
}
