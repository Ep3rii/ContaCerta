package br.app.contacerta.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MoneyTest {
    @Test
    fun `soma e subtrai em centavos exatos`() {
        val a = Money(10_01)
        val b = Money(20_02)
        assertEquals(Money(30_03), a + b)
        assertEquals(Money(-10_01), a - b)
        assertEquals(Money(10_01), -(-a))
    }

    @Test
    fun `soma de cem mil centavos nao perde precisao`() {
        val total = (1..100_000).fold(Money.ZERO) { acc, _ -> acc + Money(1) }
        assertEquals(Money(100_000), total)
    }

    @Test
    fun `aceita o maior valor de lancamento e soma muitos deles sem estourar`() {
        val max = Money(Money.MAX_LANCAMENTO_CENTS)
        val soma = (1..100_000).fold(Money.ZERO) { acc, _ -> acc + max }
        assertEquals(Money(Money.MAX_LANCAMENTO_CENTS * 100_000), soma)
    }

    @Test
    fun `estouro de Long lanca excecao em vez de virar valor errado`() {
        assertFailsWith<ArithmeticException> { Money(Long.MAX_VALUE) + Money(1) }
    }

    @Test
    fun `comparacao e predicados`() {
        assertTrue(Money(5) > Money(4))
        assertTrue(Money.ZERO.isZero)
        assertTrue(Money(1).isPositive)
        assertEquals(Money(7), Money(-7).abs())
    }
}
