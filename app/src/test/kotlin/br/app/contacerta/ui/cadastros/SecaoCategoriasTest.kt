package br.app.contacerta.ui.cadastros

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.testutil.Dados
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Spec 005, US3: como a lista de categorias é dividida. */
class SecaoCategoriasTest {
    private val ambos = Categoria("c-amb", "Saques", TipoCategoria.AMBOS)
    private val antiga = Dados.alimentacao.copy(id = "c-ant", arquivada = true)
    private val estado =
        CadastrosUiState(
            categorias = listOf(Dados.lazer, ambos, antiga, Dados.alimentacao, Dados.receitas, Dados.transfSaida),
            grupos = listOf(Dados.necessidades, Dados.desejos),
        )

    private fun secoes(aba: AbaCategorias): List<Pair<FaixaRegra?, List<Categoria>>> =
        SecaoCategorias.de(estado, aba).map { it.faixa to it.categorias }

    @Test
    fun `despesas por faixa, depois as sem regra e as arquivadas`() {
        val esperado =
            listOf(
                FaixaRegra.NECESSIDADES to listOf(Dados.alimentacao),
                FaixaRegra.DESEJOS to listOf(Dados.lazer),
                null to listOf(ambos),
                null to listOf(antiga),
            )
        assertEquals(esperado, secoes(AbaCategorias.DESPESAS))
    }

    @Test
    fun `entradas ficam numa secao so, e as de transferencia nao aparecem`() {
        assertEquals(listOf(null to listOf(ambos, Dados.receitas)), secoes(AbaCategorias.RECEITAS))
        assertTrue(AbaCategorias.entries.none { secoes(it).flatMap { s -> s.second }.contains(Dados.transfSaida) })
    }
}
