package br.app.contacerta.domain.filter

import kotlin.test.Test
import kotlin.test.assertEquals

class TextoNormalizadoTest {
    @Test
    fun `remove acentos, maiusculas e espacos extras`() {
        assertEquals("alimentacao", TextoNormalizado.normalizar("Alimentação"))
        assertEquals("pix maria", TextoNormalizado.normalizar("  PIX   Maria "))
        assertEquals("cef 1", TextoNormalizado.normalizar("CEF\t1"))
        assertEquals("doacoes e ajuda familiar", TextoNormalizado.normalizar("Doações e Ajuda Familiar"))
    }

    @Test
    fun `nomes equivalentes tem a mesma chave`() {
        assertEquals(
            TextoNormalizado.normalizar("Itaú"),
            TextoNormalizado.normalizar("ITAU "),
        )
    }

    @Test
    fun `contem ignora acentos e maiusculas`() {
        assertEquals(true, TextoNormalizado.contem("Transferência PIX recebida", "pix"))
        assertEquals(true, TextoNormalizado.contem("Café da manhã", "CAFE"))
        assertEquals(false, TextoNormalizado.contem("Mercado", "pix"))
    }
}
