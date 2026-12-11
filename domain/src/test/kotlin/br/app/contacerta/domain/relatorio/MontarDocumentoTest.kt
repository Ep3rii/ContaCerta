package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResultadoFaixa
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.relatorio.CelulaRelatorio.Texto
import br.app.contacerta.domain.relatorio.CelulaRelatorio.Valor
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** Documento do relatório exportado (spec 014, US4): mesmas seções e números da tela. */
class MontarDocumentoTest {
    private val relatorio =
        RelatorioDoPeriodo.VAZIO.copy(
            receitas = Variacao(Money(600_000), Money(500_000)),
            despesas = Variacao(Money(250_000), Money(200_000)),
            saldo = Variacao(Money(350_000), Money(300_000)),
            compromissos = listOf(CompromissoDoMes(Periodo(4, 2026), Money(50_000), Money.ZERO)),
        )
    private val mercado =
        Lancamento(
            "m",
            LocalDate(2026, 3, 6),
            TipoLancamento.SAIDA,
            "cc",
            descricao = "Mercado",
            categoriaId = "mer",
            grupoId = "g",
            saida = Money(30_000),
        )

    private fun documento() =
        MontarDocumento.montar(
            EntradaDocumento(
                rotuloPeriodo = "Março de 2026",
                geradoEm = LocalDateTime(2026, 4, 2, 9, 5),
                relatorio = relatorio,
                regra = ResultadoRegra(Money(600_000), listOf(ResultadoFaixa(FaixaRegra.NECESSIDADES, Money(150_000), 50, true))),
                nomesFaixas = mapOf(FaixaRegra.NECESSIDADES to "Essenciais"),
                despesasPorCategoria = listOf(TotalCategoria("mer", "Mercado", Money(30_000))),
                despesasPorForma = listOf("Crédito" to Money(30_000)),
                lancamentos = listOf(mercado),
                nomesContas = mapOf("cc" to "Cartão"),
                nomesCategorias = mapOf("mer" to "Mercado"),
            ),
        )

    @Test
    fun `titulo, data de geracao e secoes na ordem da tela`() {
        val d = documento()
        assertEquals("Relatório ContaCerta: Março de 2026", d.titulo)
        assertEquals("Gerado em 02/04/2026 às 09:05", d.subtitulo)
        assertEquals(
            listOf(
                "Resumo",
                "Despesas por categoria",
                "Receitas por categoria",
                "Despesas por conta",
                "Despesas por forma",
                "Regra 50/30/20",
                "Maiores gastos",
                "Compromissos dos próximos meses",
                "Lançamentos",
            ),
            d.secoes.map { it.titulo },
        )
    }

    @Test
    fun `resumo com o anterior e a variacao, e regra com o nome escolhido`() {
        val d = documento()
        assertEquals(listOf(Texto("Receitas"), Valor(Money(600_000)), Valor(Money(500_000)), Texto("20%")), d.secoes[0].linhas[0])
        assertEquals(listOf(Texto("Essenciais"), Valor(Money(150_000)), Texto("25%"), Texto("50%")), d.secoes[5].linhas.single())
    }

    @Test
    fun `lancamentos com entrada e saida em colunas`() {
        val linha = documento().secoes.last().linhas.single()
        assertEquals(listOf(Texto("Mercado"), Texto("Mercado"), Texto("Cartão")), linha.subList(1, 4))
        assertEquals(listOf(Valor(Money.ZERO), Valor(Money(30_000))), linha.subList(4, 6))
    }
}
