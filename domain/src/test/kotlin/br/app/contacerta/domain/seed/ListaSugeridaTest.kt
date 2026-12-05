package br.app.contacerta.domain.seed

import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.TipoCategoria
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ListaSugeridaTest {
    private val lista = ListaSugerida.gerar()

    @Test
    fun `tem 10 contas, 22 categorias e 9 grupos do documento de referencia`() {
        assertEquals(
            listOf(
                "Banco do Brasil",
                "Itaú",
                "CEF 1",
                "CEF 2",
                "Sicredi",
                "Inter",
                "Nubank",
                "Mercado Pago",
                "Honda",
                "C6 Bank",
            ),
            lista.contas.map { it.nome },
        )
        assertEquals(22, lista.categorias.size)
        assertEquals(9, lista.grupos.size)
    }

    @Test
    fun `nomes sao unicos pela chave normalizada`() {
        listOf(
            lista.contas.map { it.nome },
            lista.categorias.map { it.nome },
            lista.grupos.map { it.nome },
        ).forEach { nomes ->
            assertEquals(nomes.size, nomes.map(TextoNormalizado::normalizar).toSet().size)
        }
    }

    @Test
    fun `tipos das categorias seguem o FR-017`() {
        val tipo = lista.categorias.associate { it.nome to it.tipo }
        assertEquals(TipoCategoria.RECEITA, tipo["Receitas"])
        assertEquals(TipoCategoria.RECEITA, tipo["Reembolsos"])
        assertEquals(TipoCategoria.TRANSFERENCIA, tipo["TRANSF ENTRADA"])
        assertEquals(TipoCategoria.TRANSFERENCIA, tipo["TRANSF SAIDA"])
        listOf(
            "Poupança e Investimentos",
            "Não Classificado",
            "Pagamentos a Terceiros",
            "Saques",
            "Doações e Ajuda Familiar",
        )
            .forEach { assertEquals(TipoCategoria.AMBOS, tipo[it], it) }
        assertEquals(13, lista.categorias.count { it.tipo == TipoCategoria.DESPESA })
    }

    @Test
    fun `faixas dos grupos seguem o FR-015`() {
        val faixa = lista.grupos.associate { it.nome to it.faixa }
        assertEquals(FaixaRegra.NECESSIDADES, faixa["Necessidades"])
        assertEquals(FaixaRegra.NECESSIDADES, faixa["Dívida"])
        assertEquals(FaixaRegra.DESEJOS, faixa["Desejos"])
        assertEquals(FaixaRegra.FUTURO, faixa["Futuro financeiro"])
        assertEquals(5, faixa.values.count { it == FaixaRegra.NENHUMA })
    }

    @Test
    fun `grupos padrao apontam para grupos existentes e so nos casos inequivocos`() {
        val grupoPorId = lista.grupos.associateBy { it.id }
        val padrao =
            lista.categorias.associate {
                it.nome to
                    it.grupoPadraoId?.let { id -> grupoPorId.getValue(id).nome }
            }
        assertEquals("Receita", padrao["Receitas"])
        assertEquals("Transferência", padrao["TRANSF ENTRADA"])
        assertEquals("Futuro financeiro", padrao["Poupança e Investimentos"])
        assertEquals("Necessidades", padrao["Moradia"])
        assertEquals("Desejos", padrao["Lazer e Bem-estar"])
        assertEquals("A classificar", padrao["Não Classificado"])
        assertNull(padrao["Cartão de Crédito"])
        assertTrue(lista.categorias.all { it.grupoPadraoId == null || it.grupoPadraoId in grupoPorId })
    }

    @Test
    fun `lista sugerida nao contem lancamentos (FR-026)`() {
        assertTrue(ListaSugerida::class.java.declaredFields.none { it.name.contains("lancamento", ignoreCase = true) })
    }
}
