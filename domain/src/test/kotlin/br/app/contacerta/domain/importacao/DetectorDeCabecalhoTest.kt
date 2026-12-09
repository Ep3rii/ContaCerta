package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Planilhas no formato de bancos e apps (nomes de coluna inventados no estilo de cada um, sem dados reais). */
class DetectorDeCabecalhoTest {
    private fun linha(vararg c: String) = c.map { if (it.isEmpty()) Celula.Vazia else Celula.Texto(it) }

    private fun ler(
        linhas: List<List<Celula>>,
        aba: String = "Extrato",
    ): List<ResultadoLinha> {
        val d = assertNotNull(DetectorDeCabecalho.detectar(linhas.iterator()))
        val parser = ParserLinha(d.mapeamento, aba, d.ordem)
        return d.linhas.asSequence().map(parser::interpretar).toList()
    }

    private fun validas(r: List<ResultadoLinha>) = r.filterIsInstance<ResultadoLinha.Valida>().map { it.linha }

    @Test
    fun `extrato com titulo em cima e coluna de valor com sinal`() {
        val l =
            validas(
                ler(
                    listOf(
                        linha("Banco Exemplo - Extrato"),
                        linha("Período: 01/03/2026 a 31/03/2026"),
                        linha(),
                        linha("Data Lançamento", "Histórico", "Valor (R$)", "Saldo (R$)"),
                        linha("10/03/2026", "PIX RECEBIDO", "1.500,00", "2.000,00"),
                        linha("11/03/2026", "COMPRA CARTAO", "-87,30", "1.912,70"),
                    ),
                ),
            )
        assertEquals(2, l.size)
        assertEquals(Money(150_000), l[0].entrada)
        assertEquals(Money(8_730), l[1].saida)
        assertEquals("PIX RECEBIDO", l[0].descricao)
        assertEquals("Extrato", l[0].conta)
    }

    @Test
    fun `planilha em ingles com amount, debit e credit`() {
        val l =
            validas(
                ler(
                    listOf(
                        linha("Date", "Description", "Category", "Debit", "Credit", "Account"),
                        linha("03/25/2026", "Coffee shop", "Food", "4.50", "", "Checking"),
                        linha("03/26/2026", "Salary", "Income", "", "1,200.00", "Checking"),
                    ),
                ),
            )
        assertEquals(LocalDate(2026, 3, 25), l[0].data)
        assertEquals(Money(450), l[0].saida)
        assertEquals(Money(120_000), l[1].entrada)
        assertEquals("Food", l[0].categoria)
        assertEquals("Checking", l[0].conta)
    }

    @Test
    fun `fatura no estilo date, title e amount com tipo`() {
        val l =
            validas(
                ler(
                    listOf(
                        linha("date", "title", "amount", "type"),
                        linha("2026-03-10", "Mercado", "48.73", "debit"),
                        linha("2026-03-11", "Estorno", "10.00", "credit"),
                    ),
                ),
            )
        assertEquals(Money(4_873), l[0].saida)
        assertEquals(Money(1_000), l[1].entrada)
    }

    @Test
    fun `coluna D ou C e valores com sufixo`() {
        val l =
            validas(
                ler(
                    listOf(
                        linha("Data", "Descrição", "Valor", "D/C"),
                        linha("10/03/2026", "Aluguel", "1.800,00", "D"),
                        linha("11/03/2026", "Reembolso", "50,00", "C"),
                    ),
                ),
            )
        assertEquals(Money(180_000), l[0].saida)
        assertEquals(Money(5_000), l[1].entrada)
        val sufixo = validas(ler(listOf(linha("Data", "Histórico", "Valor"), linha("10/03/2026", "Tarifa", "12,90 D"))))
        assertEquals(Money(1_290), sufixo.single().saida)
    }

    @Test
    fun `data achada pelo conteudo quando a coluna tem outro nome`() {
        val l =
            validas(
                ler(
                    listOf(
                        linha("Quando", "Descrição", "Valor"),
                        linha("10/mar/2026", "Padaria", "-12,00"),
                        linha("12/mar/2026", "Feira", "-30,00"),
                    ),
                ),
            )
        assertEquals(LocalDate(2026, 3, 10), l[0].data)
        assertEquals(Money(3_000), l[1].saida)
    }

    @Test
    fun `formato do app continua igual`() {
        val r =
            ler(
                listOf(
                    linha("Data", "Conta", "Descrição", "Entrada", "Saída"),
                    linha("10/03/2026", "Nubank", "Mercado", "", "487,30"),
                ),
            )
        val l = assertIs<ResultadoLinha.Valida>(r.single()).linha
        assertEquals(Money(48_730), l.saida)
        assertEquals("Nubank", l.conta)
    }

    @Test
    fun `aba sem cabecalho reconhecivel e ignorada`() {
        assertNull(DetectorDeCabecalho.detectar(listOf(linha("Resumo"), linha("Total", "100")).iterator()))
        assertNull(DetectorDeCabecalho.detectar(emptyList<List<Celula>>().iterator()))
        // Cabeçalho depois da linha 20 não é procurado.
        val longe = List(25) { linha("x") } + listOf(linha("Data", "Descrição"), linha("10/03/2026", "A"))
        assertNull(DetectorDeCabecalho.detectar(longe.iterator()))
    }

    @Test
    fun `sinonimos em portugues e ingles`() {
        val m = assertNotNull(MapeamentoColunas.reconhecer(linha("Dt. Movimento", "Estabelecimento", "Débito", "Crédito", "Banco")))
        assertEquals(
            setOf(CampoPlanilha.DATA, CampoPlanilha.DESCRICAO, CampoPlanilha.SAIDA, CampoPlanilha.ENTRADA, CampoPlanilha.CONTA),
            m.campos,
        )
        val en = assertNotNull(MapeamentoColunas.reconhecer(linha("Transaction Date", "Payee", "Amount", "Category")))
        assertTrue(en.ingles)
        assertEquals(1, en.indice(CampoPlanilha.DESCRICAO))
        assertEquals(2, en.indice(CampoPlanilha.VALOR))
    }
}
