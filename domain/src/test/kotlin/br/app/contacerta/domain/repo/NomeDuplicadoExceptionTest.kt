package br.app.contacerta.domain.repo

import kotlin.test.Test
import kotlin.test.assertFalse

/** Erros têm contexto, mas sem o texto digitado pela pessoa (constituição, VIII.11). */
class NomeDuplicadoExceptionTest {
    @Test
    fun `mensagem nao traz o nome digitado`() {
        assertFalse(NomeDuplicadoException("Banco da Maria").message.orEmpty().contains("Maria"))
    }
}
