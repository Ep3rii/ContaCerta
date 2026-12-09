package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ValorFlexivelTest {
    private fun br(s: String) = ValorFlexivel.interpretar(s, ingles = false)

    private fun en(s: String) = ValorFlexivel.interpretar(s, ingles = true)

    @Test
    fun `padrao brasileiro continua igual`() {
        assertEquals(Money(123_456), br("R$ 1.234,56"))
        assertEquals(Money(-48_730), br("-487,30"))
        assertEquals(Money(-48_730), br("(487,30)"))
        assertEquals(Money(123_400), br("1.234"))
        assertEquals(Money(123_456), br("1234.56"))
    }

    @Test
    fun `padrao ingles e moedas`() {
        assertEquals(Money(123_456), en("1,234.56"))
        assertEquals(Money(123_456), br("1,234.56"))
        assertEquals(Money(-4_500), en("-$45.00"))
        assertEquals(Money(1_000), en("USD 10.00"))
        assertEquals(Money(1_000), br("US$ 10,00"))
        assertEquals(Money(1_000), en("€10"))
        assertEquals(Money(123_400), en("1,234"))
        assertEquals(Money(123), br("1,234"))
    }

    @Test
    fun `sinal no fim e sufixo D ou C`() {
        assertEquals(Money(-4_500), br("45,00-"))
        assertEquals(Money(-4_500), br("45,00 D"))
        assertEquals(Money(4_500), br("45,00 C"))
        assertEquals(Money(4_500), en("+45.00"))
    }

    @Test
    fun `texto que nao e valor`() {
        assertNull(br("Mercado"))
        assertNull(br(""))
        assertNull(en("12abc"))
    }

    @Test
    fun `sentido pelo tipo`() {
        listOf("D", "Débito", "debit", "DR", "Saída", "Despesa", "Expense", "Withdrawal").forEach {
            assertEquals(SentidoDoValor.SAIDA, SentidoDoValor.de(it), it)
        }
        listOf("C", "Crédito", "credit", "CR", "Entrada", "Receita", "Income", "Deposit").forEach {
            assertEquals(SentidoDoValor.ENTRADA, SentidoDoValor.de(it), it)
        }
        assertNull(SentidoDoValor.de("Compra"))
    }
}
