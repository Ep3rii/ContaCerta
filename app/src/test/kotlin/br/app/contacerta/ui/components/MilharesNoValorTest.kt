package br.app.contacerta.ui.components

import androidx.compose.foundation.text.input.TextFieldState
import org.junit.Test
import kotlin.test.assertEquals

/** O ponto de milhar só aparece na tela; quem cuida do cursor é o próprio campo (OutputTransformation). */
class MilharesNoValorTest {
    private fun ver(texto: String): String {
        var mostrado = ""
        TextFieldState(texto).edit {
            with(MilharesNoValor) { transformOutput() }
            mostrado = toString()
        }
        return mostrado
    }

    @Test
    fun `ponto de milhar so na parte inteira`() {
        assertEquals("15.000", ver("15000"))
        assertEquals("1.234.567,8", ver("1234567,8"))
        assertEquals("487,30", ver("487,30"))
        assertEquals("100", ver("100"))
        assertEquals("", ver(""))
    }
}
