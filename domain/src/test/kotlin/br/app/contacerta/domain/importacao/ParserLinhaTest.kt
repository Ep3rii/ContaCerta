package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** T086 — regra I2: datas, valores, padrões e linhas ignoradas. */
class ParserLinhaTest {
    private val completo =
        MapeamentoColunas.deCabecalho(
            listOf(
                "Data",
                "Conta",
                "Descrição",
                "Categoria",
                "Subcategoria",
                "Entrada",
                "Saída",
                "Transf Entrada",
                "Transf Saída",
                "Conta Vinculada",
                "Grupo",
            ).map { Celula.Texto(it) },
        )!!
    private val minimo = MapeamentoColunas.deCabecalho(listOf("Data", "Descrição", "Saída").map { Celula.Texto(it) })!!

    private fun t(s: String) = Celula.Texto(s)

    private fun valida(r: ResultadoLinha) = assertIs<ResultadoLinha.Valida>(r).linha

    @Test
    fun `linha completa`() {
        val l =
            valida(
                ParserLinha(completo, "Aba").interpretar(
                    listOf(
                        t("10/03/2026"),
                        t("Nubank"),
                        t(" Supermercado   Pão "),
                        t("Alimentação"),
                        t("Mercado"),
                        Celula.Vazia,
                        t("R$ 1.234,56"),
                        Celula.Vazia,
                        Celula.Vazia,
                        Celula.Vazia,
                        t("Necessidades"),
                    ),
                ),
            )
        assertEquals(LocalDate(2026, 3, 10), l.data)
        assertEquals("Nubank", l.conta)
        assertEquals("Supermercado Pão", l.descricao)
        assertEquals("Mercado", l.subcategoria)
        assertEquals(Money(123_456), l.saida)
        assertEquals(Money.ZERO, l.entrada)
        assertEquals("Necessidades", l.grupo)
    }

    @Test
    fun `colunas ausentes recebem os padroes`() {
        val l = valida(ParserLinha(minimo, "Carteira").interpretar(listOf(t("2026-03-10"), Celula.Vazia, t("50"))))
        assertEquals("Carteira", l.conta)
        assertEquals("Não Classificado", l.categoria)
        assertEquals("A classificar", l.grupo)
        assertEquals("(sem descrição)", l.descricao)
        assertEquals("", l.subcategoria)
        assertEquals("", l.contaVinculada)
    }

    @Test
    fun `formatos de data`() {
        val esperado = LocalDate(2026, 3, 10)
        listOf(
            t("10/03/2026"),
            t("10-03-26"),
            t("2026-03-10"),
            t("46091"),
            Celula.Numero(46091.0),
            Celula.Numero(46091.75),
            Celula.Data(esperado),
        ).forEach { c -> assertEquals(esperado, ParserLinha.data(c), "célula $c") }
        assertEquals(LocalDate(1975, 1, 2), ParserLinha.data(t("02/01/75")))
        assertEquals(null, ParserLinha.data(t("31/02/2026")))
        assertEquals(null, ParserLinha.data(t("amanhã")))
        assertEquals(null, ParserLinha.data(Celula.Vazia))
    }

    @Test
    fun `formatos de valor e negativos viram absolutos`() {
        mapOf(
            "R$ 1.234,56" to 123_456L,
            "1.234,56" to 123_456L,
            "1234,56" to 123_456L,
            "1234.56" to 123_456L,
            "-487,30" to 48_730L,
            "(487,30)" to 48_730L,
            "R$ -10,00" to 1_000L,
            "0,005" to 1L,
            "" to 0L,
        ).forEach { (texto, cents) -> assertEquals(Money(cents), ParserLinha.valor(t(texto)), "valor \"$texto\"") }
        assertEquals(Money(48_730), ParserLinha.valor(Celula.Numero(-487.3)))
        assertEquals(Money(10), ParserLinha.valor(Celula.Numero(0.1)))
        assertEquals(null, ParserLinha.valor(t("abc")))
    }

    @Test
    fun `linhas ignoradas sao classificadas`() {
        val p = ParserLinha(minimo, "Aba")
        assertIs<ResultadoLinha.Vazia>(p.interpretar(listOf(Celula.Vazia, t("  "), Celula.Vazia)))
        assertIs<ResultadoLinha.Vazia>(p.interpretar(emptyList()))
        assertIs<ResultadoLinha.SemData>(p.interpretar(listOf(Celula.Vazia, t("Sem data"), t("10"))))
        assertIs<ResultadoLinha.SemData>(p.interpretar(listOf(t("31/02/2026"), t("Data inválida"), t("10"))))
        assertIs<ResultadoLinha.SemValor>(p.interpretar(listOf(t("10/03/2026"), t("Sem valor"), Celula.Vazia)))
        assertIs<ResultadoLinha.SemValor>(p.interpretar(listOf(t("10/03/2026"), t("Zero"), t("0,00"))))
        assertIs<ResultadoLinha.Invalida>(p.interpretar(listOf(t("10/03/2026"), t("Ilegível"), t("dez reais"))))
        assertIs<ResultadoLinha.Invalida>(p.interpretar(listOf(t("10/03/2026"), t("Grande"), t("1.000.000.000,00"))))
        assertIs<ResultadoLinha.Valida>(p.interpretar(listOf(t("10/03/2026"), t("Limite"), t("999.999.999,99"))))
    }

    @Test
    fun `linha mais curta que o cabecalho e textos longos`() {
        val l =
            valida(
                ParserLinha(
                    completo,
                    "Aba",
                ).interpretar(listOf(t("10/03/2026"), t("C".repeat(80)), t("D".repeat(200)), t("x"), t("y"), t("5"))),
            )
        assertEquals(60, l.conta.length)
        assertEquals(140, l.descricao.length)
        assertEquals(Money(500), l.entrada)
    }

    @Test
    fun `numeros em colunas de texto viram texto sem casas`() {
        val l =
            valida(
                ParserLinha(
                    completo,
                    "Aba",
                ).interpretar(listOf(t("10/03/2026"), Celula.Numero(1234.0), Celula.Numero(42.0), t("x"), t(""), t("5"))),
            )
        assertEquals("1234", l.conta)
        assertEquals("42", l.descricao)
    }
}
