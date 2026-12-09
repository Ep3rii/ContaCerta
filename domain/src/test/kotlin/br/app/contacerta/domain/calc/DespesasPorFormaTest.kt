package br.app.contacerta.domain.calc

import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.testutil.Fabrica
import kotlin.test.Test
import kotlin.test.assertEquals

class DespesasPorFormaTest {
    private val l =
        listOf(
            Fabrica.lancamento(id = "a", saida = 10_00).copy(forma = FormaTransacao.PIX),
            Fabrica.lancamento(id = "b", saida = 5_00).copy(forma = FormaTransacao.PIX),
            Fabrica.lancamento(id = "c", saida = 7_00).copy(forma = FormaTransacao.CREDITO),
            Fabrica.lancamento(id = "d", saida = 1_00),
            Fabrica.lancamento(id = "e", entrada = 99_00, categoria = Fabrica.receitas).copy(forma = FormaTransacao.PIX),
        )

    @Test
    fun `soma as despesas de cada forma, com as antigas juntas`() {
        assertEquals(
            mapOf(FormaTransacao.PIX to Money(15_00), FormaTransacao.CREDITO to Money(7_00), null to Money(1_00)),
            DespesasPorForma.calcular(l, Periodo.TODOS),
        )
    }

    @Test
    fun `filtro por forma`() {
        val f = FiltroLancamentos(forma = FormaTransacao.PIX)
        assertEquals(listOf("a", "b", "e"), l.filter { f.aceita(it, Periodo.TODOS) }.map { it.id })
        assertEquals(1, f.criterios)
    }
}
