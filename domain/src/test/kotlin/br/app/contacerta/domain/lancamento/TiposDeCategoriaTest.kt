package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.TipoCategoria
import kotlin.test.Test
import kotlin.test.assertEquals

class TiposDeCategoriaTest {
    @Test
    fun `categoria nova e de saida ou de entrada`() {
        val padrao = listOf(TipoCategoria.DESPESA, TipoCategoria.RECEITA)
        assertEquals(padrao, TiposDeCategoria.opcoes(TipoCategoria.DESPESA))
        assertEquals(padrao, TiposDeCategoria.opcoes(TipoCategoria.RECEITA))
    }

    @Test
    fun `categoria antiga de outro tipo mantem o tipo como opcao`() {
        assertEquals(TipoCategoria.AMBOS, TiposDeCategoria.opcoes(TipoCategoria.AMBOS).last())
        assertEquals(3, TiposDeCategoria.opcoes(TipoCategoria.TRANSFERENCIA).size)
    }
}
