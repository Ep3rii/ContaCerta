package br.app.contacerta.domain.calc

import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.testutil.Fabrica
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GraficosTest {
    @Test
    fun `R2 - 12 meses do ano selecionado sem transferencias`() {
        val l =
            listOf(
                Fabrica.lancamento(id = "a", data = LocalDate(2026, 1, 5), entrada = 100_00, categoria = Fabrica.receitas),
                Fabrica.lancamento(id = "b", data = LocalDate(2026, 1, 9), saida = 30_00),
                Fabrica.lancamento(id = "c", data = LocalDate(2026, 12, 31), saida = 1_00),
                Fabrica.lancamento(id = "t", data = LocalDate(2026, 1, 9), transfSaida = 999_00).copy(ehTransferencia = true),
                Fabrica.lancamento(id = "x", data = LocalDate(2025, 1, 9), saida = 5_00),
            )
        val g = GraficoMensal.calcular(l, Periodo(3, 2026))!!
        assertEquals(2026, g.ano)
        assertEquals(12, g.meses.size)
        assertEquals(Money(100_00), g.meses[0].receitas)
        assertEquals(Money(30_00), g.meses[0].despesas)
        assertEquals(Money(1_00), g.meses[11].despesas)
        assertEquals(Money.ZERO, g.meses[5].despesas)
    }

    @Test
    fun `R2 - com todos os anos usa o ano mais recente com dados, sem dados retorna null`() {
        val l =
            listOf(
                Fabrica.lancamento(data = LocalDate(2028, 2, 29), saida = 1),
                Fabrica.lancamento(id = "2", data = LocalDate(2025, 1, 1), saida = 1),
            )
        assertEquals(2028, GraficoMensal.calcular(l, Periodo.TODOS)!!.ano)
        assertNull(GraficoMensal.calcular(emptyList(), Periodo.TODOS))
    }

    private fun cat(n: Int) = Categoria("c$n", "Cat %02d".format(n), TipoCategoria.DESPESA)

    @Test
    fun `R3 - despesas por categoria ordenadas por valor e nome, sem transferencias nem receitas`() {
        val a = cat(1)
        val b = cat(2)
        val l =
            listOf(
                Fabrica.lancamento(id = "1", categoria = b, saida = 10_00),
                Fabrica.lancamento(id = "2", categoria = a, saida = 10_00),
                Fabrica.lancamento(id = "3", categoria = Fabrica.alimentacao, saida = 50_00),
                Fabrica.lancamento(id = "4", categoria = Fabrica.receitas, entrada = 999_00),
                Fabrica.lancamento(id = "5", categoria = Fabrica.transfSaida, saida = 77_00).copy(ehTransferencia = true),
            )
        val totais = RankingCategorias.despesasPorCategoria(l, Periodo.TODOS, listOf(a, b, Fabrica.alimentacao))
        assertEquals(listOf("Alimentação", "Cat 01", "Cat 02"), totais.map { it.nome })
        assertEquals(Money(70_00), RankingCategorias.total(totais))
    }

    @Test
    fun `R3 - rosca com 7 maiores mais Outras e ranking de 8`() {
        val cats = (1..10).map(::cat)
        val l = cats.mapIndexed { i, c -> Fabrica.lancamento(id = "l$i", categoria = c, saida = (i + 1) * 100L) }
        val totais = RankingCategorias.despesasPorCategoria(l, Periodo.TODOS, cats)
        val rosca = RankingCategorias.rosca(totais)
        assertEquals(8, rosca.size)
        assertEquals("Outras", rosca.last().nome)
        assertNull(rosca.last().categoriaId)
        assertEquals(Money(100 + 200 + 300), rosca.last().valor)
        assertEquals(8, RankingCategorias.ranking(totais).size)
        assertEquals("Cat 10", RankingCategorias.ranking(totais).first().nome)
        assertEquals(7, RankingCategorias.rosca(totais.take(7)).size)
    }

    @Test
    fun `percentual com no maximo uma casa, como o prototipo`() {
        assertEquals("20%", PercentualBr.formatar(Money(2_000), Money(10_000)))
        assertEquals("12,3%", PercentualBr.formatar(Money(1_234), Money(10_000)))
        assertEquals("33,3%", PercentualBr.formatar(Money(1), Money(3)))
        assertEquals("66,7%", PercentualBr.formatar(Money(2), Money(3)))
        assertEquals("0%", PercentualBr.formatar(Money(5), Money.ZERO))
        assertEquals("100%", PercentualBr.formatar(Money(3), Money(3)))
        assertEquals(1_000, PercentualBr.basisPoints(Money(1), Money(10)))
    }
}
