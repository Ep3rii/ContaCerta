package br.app.contacerta.domain.format

import br.app.contacerta.domain.model.Money
import kotlin.test.Test
import kotlin.test.assertEquals

class PercentualBrTest {
    @Test
    fun `uma casa decimal, zero e parte que some no arredondamento`() {
        assertEquals("12,3%", PercentualBr.formatar(Money(1_234), Money(10_000)))
        assertEquals("20%", PercentualBr.formatar(Money(2_000), Money(10_000)))
        assertEquals("0%", PercentualBr.formatar(Money.ZERO, Money(10_000)))
        assertEquals("0%", PercentualBr.formatar(Money(100), Money.ZERO))
        assertEquals("<0,1%", PercentualBr.formatar(Money(3_000), Money(6_069_010)))
        assertEquals("0,1%", PercentualBr.formatar(Money(4_500), Money(6_069_010)))
    }
}
