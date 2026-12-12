package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.testutil.Fabrica
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Fatura a lembrar no Início (spec 017, E3): fechada, com algo a pagar, vencendo em até 5 dias ou já vencida. */
class FaturaParaPagarTest {
    private val cartao = Fabrica.nubank.copy(tipo = TipoConta.CARTAO_CREDITO, diaFechamento = 5, diaVencimento = 12)
    private val compra = Fabrica.lancamento(id = "a", data = LocalDate(2026, 3, 1), saida = 300_00, conta = cartao)

    @Test
    fun `fatura fechada vencendo em ate 5 dias aparece`() {
        val f = FaturaParaPagar.proxima(listOf(cartao), listOf(compra), LocalDate(2026, 3, 8))!!
        assertEquals(cartao.id, f.cartao.id)
        assertEquals(LocalDate(2026, 3, 12), f.fatura.vencimento)
        assertEquals(Money(300_00), f.fatura.falta)
        assertEquals(4, f.diasParaVencer)
    }

    @Test
    fun `longe do vencimento, paga ou aberta nao aparece`() {
        assertNull(FaturaParaPagar.proxima(listOf(cartao), listOf(compra), LocalDate(2026, 3, 6)), "faltam 6 dias")
        val pago =
            Fabrica.lancamento(
                id = "p",
                data = LocalDate(2026, 3, 7),
                transfEntrada = 300_00,
                conta = cartao,
            ).copy(ehTransferencia = true)
        assertNull(FaturaParaPagar.proxima(listOf(cartao), listOf(compra, pago), LocalDate(2026, 3, 10)))
        assertNull(FaturaParaPagar.proxima(listOf(cartao), listOf(compra), LocalDate(2026, 3, 2)), "ainda aberta")
    }

    @Test
    fun `vencida continua aparecendo com dias negativos`() {
        val f = FaturaParaPagar.proxima(listOf(cartao), listOf(compra), LocalDate(2026, 3, 14))!!
        assertEquals(-2, f.diasParaVencer)
    }
}
