package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.Fabrica
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TransferenciaRuleTest {
    @Test
    fun `T1 - transferencia por valor nas colunas de transferencia`() {
        assertTrue(TransferenciaRule.ehTransferencia(Fabrica.lancamento(transfEntrada = 500_00), Fabrica.alimentacao))
        assertTrue(TransferenciaRule.ehTransferencia(Fabrica.lancamento(transfSaida = 1), Fabrica.naoClassificado))
    }

    @Test
    fun `T1 - transferencia pelo tipo da categoria mesmo renomeada`() {
        val renomeada = Fabrica.transfEntrada.copy(nome = "Recebido de outra conta")
        assertTrue(TransferenciaRule.ehTransferencia(Fabrica.lancamento(entrada = 100_00), renomeada))
    }

    @Test
    fun `T1 - lancamento comum nao e transferencia`() {
        assertFalse(TransferenciaRule.ehTransferencia(Fabrica.lancamento(saida = 48_730), Fabrica.alimentacao))
        assertFalse(TransferenciaRule.ehTransferencia(Fabrica.lancamento(saida = 1), null))
    }

    @Test
    fun `T2 - recebido e enviado somam colunas Transf e Entrada-Saida das transferencias`() {
        val viaColuna = Fabrica.lancamento(transfEntrada = 500_00).copy(ehTransferencia = true)
        val viaCategoria =
            Fabrica.lancamento(
                entrada = 300_00,
                categoria = Fabrica.transfEntrada,
            ).copy(ehTransferencia = true)
        val enviada = Fabrica.lancamento(saida = 200_00, transfSaida = 50_00).copy(ehTransferencia = true)
        assertEquals(Money(500_00), TransferenciaRule.recebido(viaColuna))
        assertEquals(Money(300_00), TransferenciaRule.recebido(viaCategoria))
        assertEquals(Money(250_00), TransferenciaRule.enviado(enviada))
        assertEquals(Money.ZERO, TransferenciaRule.enviado(viaCategoria))
    }

    @Test
    fun `T2 - lancamento comum nao tem recebido nem enviado`() {
        val comum = Fabrica.lancamento(entrada = 100_00, saida = 10_00)
        assertEquals(Money.ZERO, TransferenciaRule.recebido(comum))
        assertEquals(Money.ZERO, TransferenciaRule.enviado(comum))
    }

    @Test
    fun `L1 - tipo derivado`() {
        assertEquals(TipoLancamento.ENTRADA, TransferenciaRule.tipoDerivado(Money(1), Money.ZERO, false))
        assertEquals(TipoLancamento.SAIDA, TransferenciaRule.tipoDerivado(Money.ZERO, Money(1), false))
        assertEquals(TipoLancamento.MISTO, TransferenciaRule.tipoDerivado(Money(1), Money(1), false))
        assertEquals(TipoLancamento.TRANSFERENCIA, TransferenciaRule.tipoDerivado(Money(1), Money.ZERO, true))
    }

    @Test
    fun `materializar preenche eh_transferencia e tipo`() {
        val m =
            TransferenciaRule.materializar(
                Fabrica.lancamento(entrada = 10_00, categoria = Fabrica.transfEntrada),
                Fabrica.transfEntrada,
            )
        assertTrue(m.ehTransferencia)
        assertEquals(TipoLancamento.TRANSFERENCIA, m.tipo)
        val c =
            TransferenciaRule.materializar(
                Fabrica.lancamento(entrada = 10_00, tipo = TipoLancamento.SAIDA),
                Fabrica.receitas,
            )
        assertFalse(c.ehTransferencia)
        assertEquals(TipoLancamento.ENTRADA, c.tipo)
    }
}
