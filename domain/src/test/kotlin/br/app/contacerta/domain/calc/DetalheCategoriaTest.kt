package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** T122 — detalhamento por subcategoria (FR-021) e validação das metas (soma 100%, US6-5). */
class DetalheCategoriaTest {
    private val mercado = Subcategoria("mer", "ali", "Mercado")
    private val padaria = Subcategoria("pad", "ali", "Padaria")

    private fun l(
        id: String,
        sub: String?,
        saida: Long,
        categoria: String = "ali",
        data: LocalDate = LocalDate(2026, 3, 10),
        transf: Boolean = false,
    ) = Lancamento(id, data, TipoLancamento.SAIDA, "c", null, "x", categoria, sub, "g", saida = Money(saida), ehTransferencia = transf)

    @Test
    fun `agrupa por subcategoria com sem subcategoria, maior primeiro`() {
        val ls =
            listOf(
                l("a", "mer", 300_00),
                l("b", "mer", 100_00),
                l("c", null, 250_00),
                l("d", "pad", 50_00),
                l("e", "pad", 999_00, categoria = "outra"),
                l("f", "pad", 999_00, data = LocalDate(2026, 2, 1)),
                l("g", "pad", 999_00, transf = true),
            )
        val porSub = DetalheCategoria.despesasPorSubcategoria(ls, Periodo(3, 2026), "ali")
        val itens = DetalheCategoria.calcular(porSub, listOf(mercado, padaria))
        assertEquals(
            listOf(
                ItemDetalhe("mer", "Mercado", Money(400_00)),
                ItemDetalhe(null, "Sem subcategoria", Money(250_00)),
                ItemDetalhe("pad", "Padaria", Money(50_00)),
            ),
            itens,
        )
        assertEquals(Money(700_00), DetalheCategoria.total(itens))
        assertTrue(DetalheCategoria.calcular(emptyMap(), emptyList()).isEmpty())
    }

    @Test
    fun `metas precisam somar 100 e ficar entre 0 e 100`() {
        assertTrue(ConfigUsuario().valida)
        assertTrue(ConfigUsuario(60, 20, 20).valida)
        assertFalse(ConfigUsuario(60, 30, 20).valida)
        assertFalse(ConfigUsuario(110, -10, 0).valida)
    }
}
