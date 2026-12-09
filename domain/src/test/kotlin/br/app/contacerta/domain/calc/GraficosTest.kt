package br.app.contacerta.domain.calc

import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.testutil.Fabrica
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GraficosTest {
    private val dados =
        listOf(
            Fabrica.lancamento(id = "a", data = LocalDate(2026, 1, 5), entrada = 100_00, categoria = Fabrica.receitas),
            Fabrica.lancamento(id = "b", data = LocalDate(2026, 1, 9), saida = 30_00),
            Fabrica.lancamento(id = "c", data = LocalDate(2026, 12, 31), saida = 1_00),
            Fabrica.lancamento(id = "t", data = LocalDate(2026, 1, 9), transfSaida = 999_00).copy(ehTransferencia = true),
            Fabrica.lancamento(id = "x", data = LocalDate(2025, 1, 9), saida = 5_00),
        )

    @Test
    fun `R2 - o ano sai por mes, sem transferencias`() {
        val g = GraficoDoPeriodo.deLancamentos(dados, Periodo(0, 2026))!!
        assertEquals(Agrupamento.MES, g.agrupamento)
        assertEquals(12, g.barras.size)
        assertEquals(Money(100_00) to Money(30_00), g.barras[0].receitas to g.barras[0].despesas)
        assertEquals(Money(1_00), g.barras[11].despesas)
        assertEquals("Jan", g.barras[0].rotulo)
        assertEquals("1 a 31 de janeiro de 2026", g.barras[0].descricao)
    }

    @Test
    fun `R2 - a semana sai por dia, com o nome do dia`() {
        val g = GraficoDoPeriodo.deLancamentos(dados, Periodo.semana(LocalDate(2026, 1, 5)))!!
        assertEquals(Agrupamento.DIA, g.agrupamento)
        assertEquals(listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb"), g.barras.map { it.rotulo })
        assertEquals(Money(100_00), g.barras[1].receitas)
        assertEquals(Money(30_00), g.barras[5].despesas)
        assertEquals("09/01/2026", g.barras[5].descricao)
    }

    @Test
    fun `R2 - o mes sai por semana, de 7 em 7 dias a partir do dia 1`() {
        val g = GraficoDoPeriodo.deLancamentos(dados, Periodo(1, 2026))!!
        assertEquals(Agrupamento.SEMANA, g.agrupamento)
        assertEquals(listOf("1/1", "8/1", "15/1", "22/1", "29/1"), g.barras.map { it.rotulo })
        assertEquals(LocalDate(2026, 1, 31), g.barras.last().fim)
        assertEquals(Money(100_00) to Money.ZERO, g.barras[0].receitas to g.barras[0].despesas)
        assertEquals(Money(30_00), g.barras[1].despesas)
    }

    @Test
    fun `R2 - datas escolhidas seguem a duracao`() {
        fun agrupa(dias: Int) = GraficoDoPeriodo.agrupamento(LocalDate(2026, 1, 1), LocalDate(2026, 1, 1).plus(DatePeriod(days = dias - 1)))
        assertEquals(listOf(Agrupamento.DIA, Agrupamento.DIA, Agrupamento.SEMANA, Agrupamento.SEMANA), listOf(1, 14, 15, 92).map(::agrupa))
        assertEquals(listOf(Agrupamento.MES, Agrupamento.MES, Agrupamento.ANO), listOf(93, 731, 732).map(::agrupa))
        val g = GraficoDoPeriodo.deLancamentos(dados, Periodo.entre(LocalDate(2025, 12, 20), LocalDate(2026, 4, 10)))!!
        assertEquals(listOf("Dez", "Jan", "Fev", "Mar", "Abr"), g.barras.map { it.rotulo })
        assertEquals(LocalDate(2025, 12, 20), g.barras.first().inicio)
        assertEquals(LocalDate(2026, 4, 10), g.barras.last().fim)
    }

    @Test
    fun `R2 - todo o periodo vai do primeiro ao ultimo lancamento, e sem dados nao ha grafico`() {
        val g = GraficoDoPeriodo.deLancamentos(dados, Periodo.TODOS)!!
        assertEquals(Agrupamento.MES, g.agrupamento)
        assertEquals(LocalDate(2025, 1, 9)..LocalDate(2026, 12, 31), g.intervalo)
        assertEquals(24, g.barras.size)
        val antigo = Fabrica.lancamento(id = "v", data = LocalDate(2020, 6, 1), saida = 1)
        val anos = GraficoDoPeriodo.deLancamentos(dados + antigo, Periodo.TODOS)!!
        assertEquals(listOf("2020", "2021", "2022", "2023", "2024", "2025", "2026"), anos.barras.map { it.rotulo })
        assertEquals(Money(1) to Money(5_00), anos.barras[0].despesas to anos.barras[5].despesas)
        assertNull(GraficoDoPeriodo.deLancamentos(emptyList(), Periodo.TODOS))
        assertTrue(GraficoDoPeriodo.deLancamentos(dados, Periodo(6, 2026))!!.semValores)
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
