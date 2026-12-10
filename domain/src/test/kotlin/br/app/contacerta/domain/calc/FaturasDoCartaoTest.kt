package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.testutil.Fabrica
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FaturasDoCartaoTest {
    private val cartao = Fabrica.nubank.copy(tipo = TipoConta.CARTAO_CREDITO, diaFechamento = 5, diaVencimento = 12)

    private fun compra(
        id: String,
        dia: LocalDate,
        valor: Long,
    ) = Fabrica.lancamento(id = id, data = dia, saida = valor, conta = cartao)

    private fun pagamento(
        id: String,
        dia: LocalDate,
        valor: Long,
    ) = Fabrica.lancamento(id = id, data = dia, transfEntrada = valor, conta = cartao).copy(ehTransferencia = true)

    @Test
    fun `compra no dia do fechamento vai para a fatura seguinte, e o vencimento vem depois do fechamento`() {
        assertEquals(LocalDate(2026, 3, 5), FaturasDoCartao.fechamento(LocalDate(2026, 3, 4), 5))
        assertEquals(LocalDate(2026, 4, 5), FaturasDoCartao.fechamento(LocalDate(2026, 3, 5), 5))
        assertEquals(LocalDate(2026, 2, 28), FaturasDoCartao.fechamento(LocalDate(2026, 2, 10), 31))
        val faturas = FaturasDoCartao.calcular(cartao, listOf(compra("a", LocalDate(2026, 3, 4), 100_00)), LocalDate(2026, 3, 4))
        assertEquals(LocalDate(2026, 3, 12), faturas.single().vencimento)
        val virada = cartao.copy(diaFechamento = 25, diaVencimento = 3)
        assertEquals(LocalDate(2026, 4, 3), FaturasDoCartao.calcular(virada, emptyList(), LocalDate(2026, 3, 10)).single().vencimento)
    }

    @Test
    fun `pagamento quita a mais antiga primeiro, e parcial mostra o que falta`() {
        val l =
            listOf(
                compra("a", LocalDate(2026, 2, 10), 300_00),
                compra("b", LocalDate(2026, 3, 1), 200_00),
                compra("c", LocalDate(2026, 3, 10), 50_00),
                pagamento("p", LocalDate(2026, 3, 12), 400_00),
            )
        val f = FaturasDoCartao.calcular(cartao, l, LocalDate(2026, 3, 20))
        assertEquals(listOf(LocalDate(2026, 4, 5), LocalDate(2026, 3, 5)), f.map { it.fechamento })
        val marco = f[1]
        assertEquals(Money(500_00) to Money(400_00), marco.total to marco.pago)
        assertEquals(Money(100_00), marco.falta)
        assertEquals(SituacaoFatura.FECHADA, marco.situacao)
        assertEquals(SituacaoFatura.ABERTA, f[0].situacao)
        assertEquals(Money(50_00), f[0].falta)
        assertEquals(listOf(SituacaoFatura.FECHADA, SituacaoFatura.ABERTA), FaturasDoCartao.emOrdemDeAtencao(f).map { it.situacao })
    }

    @Test
    fun `parcelas futuras formam faturas futuras, e cartao sem dia nao tem fatura`() {
        val l = listOf(compra("a", LocalDate(2026, 3, 10), 10_00), compra("b", LocalDate(2026, 6, 10), 10_00))
        val f = FaturasDoCartao.calcular(cartao, l, LocalDate(2026, 3, 20))
        assertEquals(SituacaoFatura.FUTURA, f.first().situacao)
        assertTrue(FaturasDoCartao.calcular(cartao.copy(diaFechamento = null), l, LocalDate(2026, 3, 20)).isEmpty())
        val quitada = FaturasDoCartao.calcular(cartao, l.take(1) + pagamento("p", LocalDate(2026, 3, 20), 10_00), LocalDate(2026, 3, 20))
        assertEquals(SituacaoFatura.PAGA, quitada.single().situacao)
    }

    @Test
    fun `futuras em ordem de vencimento e pagas da mais recente`() {
        val parcelas = (0 until 4).map { compra("p$it", LocalDate(2026, 3 + it, 10), 10_00) }
        val f = FaturasDoCartao.emOrdemDeAtencao(FaturasDoCartao.calcular(cartao, parcelas, LocalDate(2026, 3, 20)))
        val futuras = f.filter { it.situacao == SituacaoFatura.FUTURA }.map { it.fechamento }
        assertEquals(futuras.sorted(), futuras)
        assertEquals(SituacaoFatura.ABERTA, f.first().situacao)
    }
}
