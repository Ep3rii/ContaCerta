package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.testutil.Fabrica
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ResumoPeriodoTest {
    private val marco = Periodo(3, 2026)

    private val lancamentos =
        listOf(
            Fabrica.lancamento(id = "sal", entrada = 1_000_000, categoria = Fabrica.receitas),
            Fabrica.lancamento(id = "mer", saida = 48_730),
            Fabrica.lancamento(id = "fut", data = LocalDate(2026, 3, 30), saida = 10_000),
            Fabrica.lancamento(id = "mix", entrada = 15_000, saida = 1_250),
            Fabrica.lancamento(id = "ts", transfSaida = 50_000).copy(ehTransferencia = true),
            Fabrica.lancamento(id = "te", transfEntrada = 50_000).copy(ehTransferencia = true),
            Fabrica.lancamento(id = "d1", entrada = 25_000, categoria = Fabrica.transfEntrada).copy(ehTransferencia = true),
            Fabrica.lancamento(id = "abr", data = LocalDate(2026, 4, 1), saida = 99_999),
        )

    @Test
    fun `R1 - receitas, despesas, resultado, transferido e quantidade`() {
        val r = ResumoPeriodo.calcular(lancamentos, marco)
        assertEquals(Money(1_015_000), r.receitas)
        assertEquals(Money(59_980), r.despesas)
        assertEquals(Money(955_020), r.resultado)
        assertEquals(Money(75_000), r.transferido)
        assertEquals(7, r.quantidade)
    }

    @Test
    fun `datas futuras dentro do periodo entram nos totais`() {
        val r = ResumoPeriodo.calcular(lancamentos.filter { it.id == "fut" }, marco)
        assertEquals(Money(10_000), r.despesas)
    }

    @Test
    fun `resultado negativo e periodo vazio`() {
        val r = ResumoPeriodo.calcular(listOf(Fabrica.lancamento(saida = 100)), marco)
        assertEquals(Money(-100), r.resultado)
        val vazio = ResumoPeriodo.calcular(emptyList(), marco)
        assertEquals(Resumo.VAZIO, vazio)
    }

    @Test
    fun `todos os meses de todos os anos considera tudo`() {
        assertEquals(8, ResumoPeriodo.calcular(lancamentos, Periodo.TODOS).quantidade)
    }
}
