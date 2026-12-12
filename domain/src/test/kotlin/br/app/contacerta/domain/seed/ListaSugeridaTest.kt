package br.app.contacerta.domain.seed

import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ListaSugeridaTest {
    private val lista = ListaSugerida.gerar()

    @Test
    fun `tem os 10 bancos populares como conta corrente`() {
        assertEquals(
            listOf("Nubank", "Itaú", "Bradesco", "Banco do Brasil", "Caixa", "Santander", "Inter", "C6 Bank", "Mercado Pago", "PicPay"),
            lista.contas.map { it.nome },
        )
        assertTrue(lista.contas.all { it.tipo == TipoConta.CORRENTE })
        assertEquals(10, lista.contas.map { it.cor }.toSet().size)
    }

    @Test
    fun `tem 5 categorias de saida e 5 de entrada, alem das internas de transferencia`() {
        val porTipo = lista.categorias.groupBy({ it.tipo }, { it.nome })
        assertEquals(listOf("Moradia", "Alimentação", "Transporte", "Lazer", "Investimentos"), porTipo[TipoCategoria.DESPESA])
        assertEquals(listOf("Salário", "Renda extra", "Rendimentos", "Vendas", "Reembolsos"), porTipo[TipoCategoria.RECEITA])
        assertEquals(listOf("TRANSF ENTRADA", "TRANSF SAIDA"), porTipo[TipoCategoria.TRANSFERENCIA])
        assertEquals(null, porTipo[TipoCategoria.AMBOS])
    }

    @Test
    fun `as saidas cobrem as tres faixas da regra 50-30-20`() {
        val grupoPorId = lista.grupos.associateBy { it.id }
        val faixas =
            lista.categorias
                .filter { it.tipo == TipoCategoria.DESPESA }
                .map { grupoPorId.getValue(it.grupoPadraoId!!).faixa }
                .toSet()
        assertEquals(setOf(FaixaRegra.NECESSIDADES, FaixaRegra.DESEJOS, FaixaRegra.FUTURO), faixas)
        assertTrue(lista.categorias.all { it.grupoPadraoId in grupoPorId })
    }

    @Test
    fun `nomes sao unicos pela chave normalizada`() {
        listOf(lista.contas.map { it.nome }, lista.categorias.map { it.nome }, lista.grupos.map { it.nome }).forEach { nomes ->
            assertEquals(nomes.size, nomes.map(TextoNormalizado::normalizar).toSet().size)
        }
    }

    @Test
    fun `grupos da planilha de referencia continuam conhecidos na importacao`() {
        assertEquals(FaixaRegra.NECESSIDADES, ListaSugerida.faixaDoGrupo("dívida"))
        assertEquals(FaixaRegra.FUTURO, ListaSugerida.faixaDoGrupo("Futuro financeiro"))
        assertTrue(ListaSugerida.conheceGrupo("Patrimonial"))
        assertEquals(FaixaRegra.NENHUMA, ListaSugerida.faixaDoGrupo("Outro"))
    }

    @Test
    fun `lista sugerida nao contem lancamentos (FR-026)`() {
        assertTrue(ListaSugerida::class.java.declaredFields.none { it.name.contains("lancamento", ignoreCase = true) })
    }

    @Test
    fun `so os bancos escolhidos viram contas, na ordem da lista, e as categorias vem todas`() {
        val lista = ListaSugerida.gerar(bancos = setOf("Inter", "Nubank"))
        assertEquals(listOf("Nubank", "Inter"), lista.contas.map { it.nome })
        assertEquals(listOf(0, 1), lista.contas.map { it.ordem })
        assertEquals(ListaSugerida.gerar().categorias.map { it.nome }, lista.categorias.map { it.nome })
        assertTrue(ListaSugerida.gerar(bancos = emptySet()).contas.isEmpty())
        assertEquals(10, ListaSugerida.bancos.size)
    }

    @Test
    fun `carteira so entra quando marcada e e do tipo carteira`() {
        assertTrue(ListaSugerida.gerar().contas.none { it.nome == ListaSugerida.CARTEIRA })
        val contas = ListaSugerida.gerar(bancos = setOf("Nubank", ListaSugerida.CARTEIRA)).contas
        assertEquals(listOf("Nubank", "Carteira"), contas.map { it.nome })
        assertEquals(TipoConta.CARTEIRA, contas.last().tipo)
        assertEquals("carteira", contas.last().icone)
        assertEquals(11, ListaSugerida.opcoesDeConta.size)
    }
}
