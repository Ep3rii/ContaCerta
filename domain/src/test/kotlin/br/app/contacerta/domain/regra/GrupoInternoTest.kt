package br.app.contacerta.domain.regra

import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.seed.ListaSugerida
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec 005, US1: qual grupo gravado representa cada opção da regra. */
class GrupoInternoTest {
    private fun faltam(grupos: List<Grupo>): List<Grupo> = GrupoInterno.faltantes(grupos) { "novo" }

    @Test
    fun `lista sugerida so nao tem o grupo Fora da regra`() {
        assertEquals(listOf("Fora da regra"), faltam(ListaSugerida.gerar().grupos).map { it.nome })
    }

    @Test
    fun `app vazio ganha os seis grupos, e depois nao falta nenhum`() {
        val criados = faltam(emptyList())
        assertEquals(GrupoInterno.entries.map { it.nome }, criados.map { it.nome })
        assertEquals(emptyList(), faltam(criados))
    }

    @Test
    fun `cada faixa usa o grupo com o nome dela, e nao outro da mesma faixa`() {
        val grupos = ListaSugerida.gerar().grupos.reversed()
        assertEquals("Necessidades", GrupoInterno.daFaixa(FaixaRegra.NECESSIDADES).em(grupos)?.nome)
        assertEquals("Futuro financeiro", GrupoInterno.daFaixa(FaixaRegra.FUTURO).em(grupos)?.nome)
    }

    @Test
    fun `grupo renomeado continua representando a faixa`() {
        val lazer = Grupo("g", "Lazer", FaixaRegra.DESEJOS)
        assertEquals(lazer, GrupoInterno.DESEJOS.em(listOf(lazer)))
        assertEquals(false, faltam(listOf(lazer)).any { it.faixa == FaixaRegra.DESEJOS })
    }

    @Test
    fun `nome usado em outra faixa nao impede criar o grupo`() {
        val trocado = Grupo("g", "Necessidades", FaixaRegra.DESEJOS)
        val grupos = faltam(listOf(trocado)) + trocado
        assertEquals("Necessidades (regra)", GrupoInterno.NECESSIDADES.em(grupos)?.nome)
        assertEquals(emptyList(), faltam(grupos))
    }
}
