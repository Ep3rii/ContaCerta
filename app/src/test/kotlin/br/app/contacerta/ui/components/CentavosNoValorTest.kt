package br.app.contacerta.ui.components

import androidx.compose.foundation.text.input.TextFieldState
import org.junit.Test
import kotlin.test.assertEquals

/** Exibição do valor digitado a partir dos centavos (spec 015, C1). */
class CentavosNoValorTest {
    private fun mostrado(digitos: String): String {
        var mostrado = ""
        TextFieldState(digitos).edit {
            with(CentavosNoValor) { transformOutput() }
            mostrado = toString()
        }
        return mostrado
    }

    @Test
    fun `digitos aparecem como reais`() {
        assertEquals("", mostrado(""))
        assertEquals("0,04", mostrado("4"))
        assertEquals("0,45", mostrado("45"))
        assertEquals("4,59", mostrado("459"))
        assertEquals("45,90", mostrado("4590"))
        assertEquals("1.234,56", mostrado("123456"))
        assertEquals("4.590,00", mostrado("459000"))
        assertEquals("1.234.567,89", mostrado("123456789"))
        assertEquals("-1.000,00", mostrado("-100000"))
        assertEquals("-0,05", mostrado("-5"))
    }
}
