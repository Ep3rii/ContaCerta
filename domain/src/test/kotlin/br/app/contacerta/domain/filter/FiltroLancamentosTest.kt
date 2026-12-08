package br.app.contacerta.domain.filter

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.Fabrica
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FiltroLancamentosTest {
    private val base =
        listOf(
            Fabrica.lancamento(id = "pix", data = LocalDate(2026, 3, 10), descricao = "PIX Maria", saida = 100_00),
            Fabrica.lancamento(id = "cafe", data = LocalDate(2026, 3, 12), descricao = "Café da manhã", saida = 15_00),
            Fabrica.lancamento(
                id = "sal",
                data = LocalDate(2026, 3, 5),
                descricao = "Salário",
                entrada = 5_000_00,
                categoria = Fabrica.receitas,
                conta = Fabrica.inter,
            ),
            Fabrica.lancamento(id = "abr", data = LocalDate(2026, 4, 2), descricao = "Pix aluguel", saida = 1_500_00),
            Fabrica.lancamento(
                id = "ts",
                data = LocalDate(2026, 3, 11),
                descricao = "Reserva",
                transfSaida = 300_00,
                tipo = TipoLancamento.TRANSFERENCIA,
            )
                .copy(ehTransferencia = true, transferenciaId = "t1", contaVinculadaId = Fabrica.bb.id),
            Fabrica.lancamento(
                id = "te",
                data = LocalDate(2026, 3, 11),
                descricao = "Reserva",
                conta = Fabrica.bb,
                transfEntrada = 300_00,
                tipo = TipoLancamento.TRANSFERENCIA,
            )
                .copy(ehTransferencia = true, transferenciaId = "t1", contaVinculadaId = Fabrica.nubank.id),
        )

    private fun ids(
        filtro: FiltroLancamentos,
        periodo: Periodo = Periodo.TODOS,
        ordenacao: Ordenacao = Ordenacao.PADRAO,
    ): List<String> = FiltroLancamentos.aplicar(base, filtro, periodo, ordenacao).map { it.id }

    @Test
    fun `busca por texto ignora maiusculas e acentos (US3-1)`() {
        assertEquals(listOf("abr", "pix"), ids(FiltroLancamentos(texto = "pix")))
        assertEquals(listOf("cafe"), ids(FiltroLancamentos(texto = "CAFE")))
    }

    @Test
    fun `filtros combinados com AND e com o periodo global (US3-2)`() {
        assertEquals(listOf("pix"), ids(FiltroLancamentos(texto = "pix"), Periodo(3, 2026)))
        assertEquals(listOf("sal"), ids(FiltroLancamentos(contaId = Fabrica.inter.id)))
        assertEquals(listOf("sal"), ids(FiltroLancamentos(categoriaId = Fabrica.receitas.id)))
        assertEquals(listOf("abr"), ids(FiltroLancamentos(mes = 4)))
        val intervalo = FiltroLancamentos(dataInicial = LocalDate(2026, 3, 10), dataFinal = LocalDate(2026, 3, 11))
        assertEquals(listOf("ts", "pix"), ids(intervalo))
    }

    @Test
    fun `regra mostra so as despesas da faixa, sem receitas nem transferencias (spec 005)`() {
        val necessidades = FiltroFaixa.de(FaixaRegra.NECESSIDADES, listOf(Fabrica.necessidades, Fabrica.receita))
        val despesas = base.filter { !it.ehTransferencia && it.saida.isPositive }.map { it.id }
        assertEquals(despesas.toSet(), ids(FiltroLancamentos(regra = necessidades)).toSet())
        assertEquals(emptyList(), ids(FiltroLancamentos(regra = FiltroFaixa(FaixaRegra.DESEJOS, emptyList()))))
    }

    @Test
    fun `transferencia em par aparece uma vez, ou o lado da conta filtrada`() {
        assertEquals(listOf("ts"), ids(FiltroLancamentos(texto = "reserva")))
        assertEquals(listOf("te"), ids(FiltroLancamentos(texto = "reserva", contaId = Fabrica.bb.id)))
    }

    @Test
    fun `ordenacao por data, entrada e saida, repetir inverte (US3-4)`() {
        assertEquals(listOf("abr", "cafe", "ts", "pix", "sal"), ids(FiltroLancamentos.VAZIO))
        val saida = Ordenacao.PADRAO.alternar(CampoOrdenacao.SAIDA)
        assertEquals(CampoOrdenacao.SAIDA, saida.campo)
        assertFalse(saida.crescente)
        assertEquals("abr", ids(FiltroLancamentos.VAZIO, ordenacao = saida).first())
        val saidaCrescente = saida.alternar(CampoOrdenacao.SAIDA)
        assertTrue(saidaCrescente.crescente)
        assertEquals("abr", ids(FiltroLancamentos.VAZIO, ordenacao = saidaCrescente).last())
        assertEquals(Ordenacao(CampoOrdenacao.DATA, crescente = true), Ordenacao.PADRAO.alternar(CampoOrdenacao.DATA))
        assertEquals("sal", ids(FiltroLancamentos.VAZIO, ordenacao = Ordenacao(CampoOrdenacao.ENTRADA, false)).first())
    }

    @Test
    fun `totais do filtro sem transferencias (US3-3)`() {
        val lista = FiltroLancamentos.aplicar(base, FiltroLancamentos.VAZIO, Periodo(3, 2026), Ordenacao.PADRAO)
        val t = FiltroLancamentos.totais(lista)
        assertEquals(4, t.quantidade)
        assertEquals(Money(5_000_00), t.entradas)
        assertEquals(Money(115_00), t.saidas)
        assertEquals(Money(4_885_00), t.saldo)
    }

    @Test
    fun `filtro vazio, ativo e quantidade de criterios`() {
        assertFalse(FiltroLancamentos.VAZIO.ativo)
        assertTrue(FiltroLancamentos(texto = " x ").ativo)
        assertFalse(FiltroLancamentos(texto = "   ").ativo)
        assertEquals(3, FiltroLancamentos(contaId = "a", mes = 2, dataFinal = LocalDate(2026, 1, 1)).criterios)
    }

    @Test
    fun `lancamento simples aceito pelo predicado`() {
        val l: Lancamento = base.first()
        assertTrue(FiltroLancamentos(texto = "maria").aceita(l, Periodo(3, 2026)))
        assertFalse(FiltroLancamentos(texto = "maria").aceita(l, Periodo(4, 2026)))
    }
}
