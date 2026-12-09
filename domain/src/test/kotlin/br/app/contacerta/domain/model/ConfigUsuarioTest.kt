package br.app.contacerta.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConfigUsuarioTest {
    @Test
    fun `nome vazio volta ao padrao e nome longo e cortado`() {
        assertNull(ConfigUsuario.limparNome("   "))
        assertEquals("Essenciais", ConfigUsuario.limparNome("  Essenciais "))
        assertEquals(ConfigUsuario.NOME_MAX, ConfigUsuario.limparNome("x".repeat(40))!!.length)
    }

    @Test
    fun `nome de cada faixa e validacao`() {
        val c = ConfigUsuario(nomeNecessidades = "Essenciais", nomeFuturo = "Reserva")
        assertEquals("Essenciais", c.nome(FaixaRegra.NECESSIDADES))
        assertNull(c.nome(FaixaRegra.DESEJOS))
        assertEquals("Reserva", c.nome(FaixaRegra.FUTURO))
        assertNull(c.nome(FaixaRegra.NENHUMA))
        assertTrue(c.valida)
        assertFalse(c.copy(nomeDesejos = " ").valida)
        assertFalse(c.copy(nomeDesejos = "x".repeat(ConfigUsuario.NOME_MAX + 1)).valida)
    }
}
