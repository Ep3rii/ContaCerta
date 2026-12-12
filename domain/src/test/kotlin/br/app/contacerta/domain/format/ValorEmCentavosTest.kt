package br.app.contacerta.domain.format

import kotlin.test.Test
import kotlin.test.assertEquals

/** Valor digitado a partir dos centavos, como nos apps de banco (spec 015, C1). */
class ValorEmCentavosTest {
    @Test
    fun `digitos viram texto com centavos`() {
        assertEquals("", ValorEmCentavos.texto(""))
        assertEquals("0,04", ValorEmCentavos.texto("4"))
        assertEquals("0,45", ValorEmCentavos.texto("45"))
        assertEquals("45,90", ValorEmCentavos.texto("4590"))
        assertEquals("1234,56", ValorEmCentavos.texto("123456"))
        assertEquals("0,45", ValorEmCentavos.texto("0045"))
        assertEquals("-100,00", ValorEmCentavos.texto("-10000"))
    }

    @Test
    fun `texto salvo volta para os digitos`() {
        assertEquals("", ValorEmCentavos.digitos(""))
        assertEquals("48730", ValorEmCentavos.digitos("487,30"))
        assertEquals("123456", ValorEmCentavos.digitos("1.234,56"))
        assertEquals("-10000", ValorEmCentavos.digitos("-100,00"))
        assertEquals("", ValorEmCentavos.digitos("0,00"))
    }

    @Test
    fun `entrada guarda so digitos, sem zeros a esquerda, e o sinal quando permitido`() {
        assertEquals("4590", ValorEmCentavos.limpar("4.5,9a0", permiteNegativo = false))
        assertEquals("45", ValorEmCentavos.limpar("0045", permiteNegativo = false))
        assertEquals("", ValorEmCentavos.limpar("000", permiteNegativo = false))
        assertEquals("-12", ValorEmCentavos.limpar("-12", permiteNegativo = true))
        assertEquals("12", ValorEmCentavos.limpar("-12", permiteNegativo = false))
        assertEquals("-", ValorEmCentavos.limpar("-", permiteNegativo = true))
        assertEquals(11, ValorEmCentavos.limpar("9".repeat(20), permiteNegativo = false).length)
    }
}
