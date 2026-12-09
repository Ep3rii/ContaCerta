package br.app.contacerta.ui.components

import androidx.compose.ui.text.AnnotatedString
import org.junit.Test
import kotlin.test.assertEquals

class MilharesNoValorTest {
    private fun ver(texto: String) = MilharesNoValor.filter(AnnotatedString(texto))

    @Test
    fun `ponto de milhar so na parte inteira`() {
        assertEquals("15.000", ver("15000").text.text)
        assertEquals("1.234.567,8", ver("1234567,8").text.text)
        assertEquals("487,30", ver("487,30").text.text)
        assertEquals("", ver("").text.text)
    }

    @Test
    fun `o cursor continua no lugar certo`() {
        val t = ver("15000,5")
        assertEquals(6, t.offsetMapping.originalToTransformed(5), "antes da vírgula")
        assertEquals(8, t.offsetMapping.originalToTransformed(7), "no fim")
        assertEquals(5, t.offsetMapping.transformedToOriginal(6))
        assertEquals(2, t.offsetMapping.transformedToOriginal(3), "depois do ponto")
    }
}
