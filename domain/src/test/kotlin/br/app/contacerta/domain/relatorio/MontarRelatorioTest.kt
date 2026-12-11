package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.SeletorPeriodo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Blocos novos dos relatórios (spec 014, US3). */
class MontarRelatorioTest {
    private val nomesContas = mapOf("nu" to "Nubank", "cc" to "Cartão", "bb" to "BB")
    private val nomesCategorias = mapOf("sal" to "Salário", "free" to "Freela", "mer" to "Mercado", "alu" to "Aluguel")

    private fun lanc(
        id: String,
        data: LocalDate,
        conta: String,
        categoria: String,
        entrada: Long = 0,
        saida: Long = 0,
        transferencia: Boolean = false,
        repetirDia: Int? = null,
        repetirAte: LocalDate? = null,
    ) = Lancamento(
        id,
        data,
        if (transferencia) {
            TipoLancamento.TRANSFERENCIA
        } else if (entrada > 0) {
            TipoLancamento.ENTRADA
        } else {
            TipoLancamento.SAIDA
        },
        conta,
        descricao = id,
        categoriaId = categoria,
        grupoId = "g",
        entrada = Money(entrada),
        saida = Money(saida),
        ehTransferencia = transferencia,
        repetirDia = repetirDia,
        repetirAte = repetirAte,
    )

    private val marco =
        listOf(
            lanc("salario", LocalDate(2026, 3, 1), "nu", "sal", entrada = 500_000),
            lanc("freela", LocalDate(2026, 3, 8), "nu", "free", entrada = 100_000),
            lanc("aluguel", LocalDate(2026, 3, 5), "bb", "alu", saida = 200_000),
            lanc("mercado1", LocalDate(2026, 3, 6), "cc", "mer", saida = 30_000),
            lanc("mercado2", LocalDate(2026, 3, 12), "cc", "mer", saida = 20_000),
            lanc("reserva", LocalDate(2026, 3, 9), "nu", "alu", saida = 99_999, transferencia = true),
        )
    private val fevereiro =
        listOf(
            lanc("salario-fev", LocalDate(2026, 2, 1), "nu", "sal", entrada = 500_000),
            lanc("aluguel-fev", LocalDate(2026, 2, 5), "bb", "alu", saida = 200_000),
        )

    private fun montar(
        hoje: LocalDate = LocalDate(2026, 3, 31),
        anteriores: List<Lancamento>? = fevereiro,
        futuros: List<Lancamento> = emptyList(),
        repetindo: List<Lancamento> = emptyList(),
    ) = MontarRelatorio.montar(
        DadosRelatorio(Periodo(3, 2026), hoje, marco, anteriores, futuros, repetindo, nomesContas, nomesCategorias),
    )

    @Test
    fun `comparacao com o periodo anterior em porcentagem`() {
        val r = montar()
        assertEquals(Money(600_000), r.receitas.atual)
        assertEquals(Money(500_000), r.receitas.anterior)
        assertEquals(20, r.receitas.percentual)
        assertEquals(Money(250_000), r.despesas.atual)
        assertEquals(25, r.despesas.percentual)
        assertEquals(Money(350_000), r.saldo.atual)
        assertEquals(Money(300_000), r.saldo.anterior)
    }

    @Test
    fun `sem periodo anterior a comparacao fica sem porcentagem`() {
        val r = montar(anteriores = null)
        assertNull(r.receitas.anterior)
        assertNull(r.receitas.percentual)
        assertNull(Variacao(Money(10), Money.ZERO).percentual, "anterior zerado não tem porcentagem")
    }

    @Test
    fun `receitas por categoria e despesas por conta sem transferencias`() {
        val r = montar()
        assertEquals(listOf("Salário" to Money(500_000), "Freela" to Money(100_000)), r.receitasPorCategoria.map { it.nome to it.valor })
        assertEquals(listOf("BB" to Money(200_000), "Cartão" to Money(50_000)), r.despesasPorConta.map { it.nome to it.valor })
    }

    @Test
    fun `maiores gastos e medias`() {
        val r = montar()
        assertEquals(listOf("aluguel", "mercado1", "mercado2"), r.maioresGastos.map { it.descricao })
        assertEquals("Aluguel", r.maioresGastos.first().categoria)
        assertEquals(Money(250_000 / 31), r.mediaPorDia)
        assertEquals(Money(250_000 / 3), r.mediaPorGasto)
    }

    @Test
    fun `mes em andamento divide so pelos dias ate hoje`() {
        assertEquals(Money(250_000 / 15), montar(hoje = LocalDate(2026, 3, 15)).mediaPorDia)
    }

    @Test
    fun `compromissos somam futuros e projetam repeticoes ate o prazo`() {
        val hoje = LocalDate(2026, 3, 31)
        val futuros =
            listOf(
                lanc("tv 2/3", LocalDate(2026, 4, 10), "cc", "mer", saida = 50_000),
                lanc("tv 3/3", LocalDate(2026, 5, 10), "cc", "mer", saida = 50_000),
            )
        val repetindo =
            listOf(
                lanc(
                    "aluguel-rep",
                    LocalDate(2026, 3, 5),
                    "bb",
                    "alu",
                    saida = 200_000,
                    repetirDia = 5,
                    repetirAte = LocalDate(2026, 5, 31),
                ),
                lanc("salario-rep", LocalDate(2026, 3, 1), "nu", "sal", entrada = 500_000, repetirDia = 1),
            )
        val c = montar(hoje = hoje, futuros = futuros, repetindo = repetindo).compromissos
        assertEquals(
            listOf(Periodo(4, 2026), Periodo(5, 2026), Periodo(6, 2026), Periodo(7, 2026), Periodo(8, 2026), Periodo(9, 2026)),
            c.map {
                it.mes
            },
        )
        assertEquals(Money(250_000), c[0].aPagar)
        assertEquals(Money(250_000), c[1].aPagar)
        assertEquals(Money.ZERO, c[2].aPagar, "o aluguel termina em maio")
        assertEquals(Money(500_000), c[2].aReceber)
    }

    @Test
    fun `periodo anterior tem o mesmo tamanho e tudo nao tem`() {
        assertEquals(Periodo(2, 2026), SeletorPeriodo.anterior(Periodo(3, 2026)))
        assertEquals(Periodo(12, 2025), SeletorPeriodo.anterior(Periodo(1, 2026)))
        assertEquals(Periodo(0, 2025), SeletorPeriodo.anterior(Periodo(0, 2026)))
        val datas = Periodo.entre(LocalDate(2026, 3, 11), LocalDate(2026, 3, 20))
        assertEquals(ModoPeriodo.PERSONALIZADO, datas.modo)
        assertEquals(Periodo.entre(LocalDate(2026, 3, 1), LocalDate(2026, 3, 10)), SeletorPeriodo.anterior(datas))
        assertNull(SeletorPeriodo.anterior(Periodo.TODOS))
    }
}
