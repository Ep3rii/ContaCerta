package br.app.contacerta.domain.format

import br.app.contacerta.domain.model.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MoedaBrTest {
    @Test
    fun `formata em pt-BR com simbolo, milhar e virgula`() {
        assertEquals("R$ 1.234,56", MoedaBr.formatar(Money(123_456)))
        assertEquals("R$ 0,05", MoedaBr.formatar(Money(5)))
        assertEquals("−R$ 487,30", MoedaBr.formatar(Money(-48_730)))
        assertEquals("R$ 999.999.999,99", MoedaBr.formatar(Money(Money.MAX_LANCAMENTO_CENTS)))
    }

    @Test
    fun `formata sem simbolo para CSV`() {
        assertEquals("1234,56", MoedaBr.formatarSemSimbolo(Money(123_456)))
        assertEquals("0,50", MoedaBr.formatarSemSimbolo(Money(50)))
    }

    @Test
    fun `interpreta formatos aceitos`() {
        assertEquals(Money(123_456), MoedaBr.interpretar("R$ 1.234,56"))
        assertEquals(Money(123_456), MoedaBr.interpretar("1.234,56"))
        assertEquals(Money(123_456), MoedaBr.interpretar("1234,56"))
        assertEquals(Money(123_456), MoedaBr.interpretar("1234.56"))
        assertEquals(Money(123_400), MoedaBr.interpretar("1.234"))
        assertEquals(Money(48_730), MoedaBr.interpretar("487,3"))
        assertEquals(Money(-48_730), MoedaBr.interpretar("-487,30"))
        assertEquals(Money(-48_730), MoedaBr.interpretar("(487,30)"))
        assertEquals(Money(100_000_000), MoedaBr.interpretar("1.000.000"))
        assertEquals(Money(50), MoedaBr.interpretar("R\$\u00a00,50"))
    }

    @Test
    fun `arredonda mais de duas casas com HALF_UP`() {
        assertEquals(Money(1_235), MoedaBr.interpretar("12,345"))
        assertEquals(Money(1_234), MoedaBr.interpretar("12,344"))
    }

    @Test
    fun `texto invalido ou vazio resulta em null`() {
        assertNull(MoedaBr.interpretar(""))
        assertNull(MoedaBr.interpretar("   "))
        assertNull(MoedaBr.interpretar("abc"))
        assertNull(MoedaBr.interpretar("12,3,4"))
        assertNull(MoedaBr.interpretar("1,234.56"))
        assertNull(MoedaBr.interpretar("1.2,5"))
        assertNull(MoedaBr.interpretar("12.34.5"))
        assertNull(MoedaBr.interpretar("1.23.456"))
        assertNull(MoedaBr.interpretar("R$"))
        assertNull(MoedaBr.interpretar("-"))
    }

    @Test
    fun `valores gigantes sao saturados em vez de lancar excecao`() {
        assertEquals(Money(Long.MAX_VALUE), MoedaBr.interpretar("9".repeat(25)))
        assertEquals(Money(-Long.MAX_VALUE), MoedaBr.interpretar("-" + "9".repeat(20) + ",99"))
        assertEquals(Money(Long.MAX_VALUE), MoedaBr.deNumeroExcel(1e30))
        assertNull(MoedaBr.deNumeroExcel(Double.NaN))
        assertNull(MoedaBr.deNumeroExcel(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `numero do Excel vira centavos sem erro de ponto flutuante`() {
        assertEquals(Money(48_730), MoedaBr.deNumeroExcel(487.3))
        assertEquals(Money(30), MoedaBr.deNumeroExcel(0.1 + 0.2))
        assertEquals(Money(-1_005), MoedaBr.deNumeroExcel(-10.05))
    }
}
