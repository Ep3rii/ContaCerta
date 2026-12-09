package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InspecaoDeAbaTest {
    private fun linha(vararg c: String) = c.map { if (it.isEmpty()) Celula.Vazia else Celula.Texto(it) }

    private fun aba(vararg linhas: List<Celula>) = AbaPlanilha("Fatura", linhas.toList().asSequence())

    @Test
    fun `planilha reconhecida nao gera duvida`() {
        val a =
            assertNotNull(
                InspecaoDeAba.inspecionar(aba(linha("Data", "Descrição", "Valor"), linha("10/03/2026", "Aluguel", "-1.800,00"))),
            )
        assertNull(a.duvida)
        assertEquals(0, a.sugerido.linhaCabecalho)
        assertEquals(mapOf(0 to CampoPlanilha.DATA, 1 to CampoPlanilha.DESCRICAO, 2 to CampoPlanilha.VALOR), a.sugerido.colunas)
        assertEquals("data|descricao|valor", a.assinatura(a.sugerido))
    }

    @Test
    fun `valor unico sem sinal nem tipo pergunta o sentido`() {
        val a =
            assertNotNull(
                InspecaoDeAba.inspecionar(
                    aba(
                        linha("date", "title", "amount"),
                        linha("2026-03-10", "Mercado", "48.73"),
                        linha("2026-03-11", "Farmácia", "12.00"),
                    ),
                ),
            )
        assertEquals(DuvidaDaAba.SENTIDO_DO_VALOR, a.duvida)
        // aaaa-mm-dd não deixa dúvida entre dia e mês.
        assertEquals(false, a.datasAmbiguas(a.sugerido))
    }

    @Test
    fun `sem cabecalho reconhecivel adivinha a linha e as colunas que der`() {
        val a =
            assertNotNull(
                InspecaoDeAba.inspecionar(
                    aba(linha("Minha planilha"), linha("Quando", "O quê", "Quanto"), linha("10/03/2026", "Pão", "5,00")),
                ),
            )
        assertEquals(DuvidaDaAba.SEM_CABECALHO, a.duvida)
        assertEquals(1, a.sugerido.linhaCabecalho)
        assertEquals(listOf("Quando", "O quê", "Quanto"), a.titulos(a.sugerido))
        assertEquals(listOf("Pão"), a.amostras(a.sugerido, 1))
        assertEquals(mapOf(0 to CampoPlanilha.DATA), a.sugerido.colunas)
        assertTrue(a.datasAmbiguas(a.sugerido))
    }

    @Test
    fun `aba vazia nao e inspecionada`() {
        assertNull(InspecaoDeAba.inspecionar(aba(linha(), linha("", ""))))
    }

    @Test
    fun `sem cabecalho as colunas viram letras`() {
        val a = assertNotNull(InspecaoDeAba.inspecionar(aba(linha("10/03/2026", "Pão", "5,00"))))
        val semCabecalho = a.sugerido.copy(linhaCabecalho = null)
        assertEquals(listOf("Coluna A", "Coluna B", "Coluna C"), a.titulos(semCabecalho))
        assertNull(a.assinatura(semCabecalho))
    }

    @Test
    fun `mapeamento manual com positivo como saida`() {
        val m =
            MapeamentoManual(
                linhaCabecalho = 0,
                colunas = mapOf(0 to CampoPlanilha.DATA, 1 to CampoPlanilha.DESCRICAO, 2 to CampoPlanilha.VALOR),
                ordem = OrdemData.DIA_MES,
                positivo = SentidoDoValor.SAIDA,
            )
        assertTrue(m.utilizavel)
        val parser = ParserLinha(m.mapeamento, "Cartão", m.ordem, m.positivo)
        val compra = assertIs<ResultadoLinha.Valida>(parser.interpretar(linha("10/03/2026", "Mercado", "48,73"))).linha
        assertEquals(Money(4_873), compra.saida)
        val estorno = assertIs<ResultadoLinha.Valida>(parser.interpretar(linha("11/03/2026", "Estorno", "-10,00"))).linha
        assertEquals(Money(1_000), estorno.entrada)
        assertEquals(false, m.copy(colunas = mapOf(1 to CampoPlanilha.DESCRICAO)).utilizavel)
    }
}
