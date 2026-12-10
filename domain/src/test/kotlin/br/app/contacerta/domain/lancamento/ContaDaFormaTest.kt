package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.Fabrica
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ContaDaFormaTest {
    private val cartao = Fabrica.nubank.copy(id = "cartao", nome = "Cartão Nubank", tipo = TipoConta.CARTAO_CREDITO, diaFechamento = 5)
    private val contas = listOf(Fabrica.inter, cartao)
    private val saida = FormularioLancamento(tipo = TipoLancamento.SAIDA, contaId = Fabrica.inter.id).comForma(FormaTransacao.PIX)

    @Test
    fun `compra no credito vai para o cartao, e sai dele nas outras formas`() {
        val credito = ContaDaForma.ajustar(saida.comForma(FormaTransacao.CREDITO), contas)
        assertEquals("cartao", credito.contaId)
        assertEquals(listOf(cartao), ContaDaForma.opcoes(credito, contas))
        assertEquals(Fabrica.inter.id, ContaDaForma.ajustar(credito.comForma(FormaTransacao.DEBITO), contas).contaId)
    }

    @Test
    fun `sem cartao cadastrado vale qualquer conta, e o cartao fica fora do saldo total`() {
        val credito = saida.comForma(FormaTransacao.CREDITO)
        assertEquals(Fabrica.inter.id, ContaDaForma.ajustar(credito, listOf(Fabrica.inter)).contaId)
        assertEquals(listOf(Fabrica.inter), ContaDaForma.opcoes(credito, listOf(Fabrica.inter)))
        assertFalse(TipoConta.CARTAO_CREDITO.entraNoSaldoTotal)
    }

    @Test
    fun `transferencia para o cartao continua possivel`() {
        val pagamento = FormularioLancamento(tipo = TipoLancamento.TRANSFERENCIA, contaId = Fabrica.inter.id, contaDestinoId = "cartao")
        assertEquals(contas, ContaDaForma.opcoes(pagamento.comForma(FormaTransacao.PIX), contas))
    }

    @Test
    fun `escolher o cartao numa saida passa a forma para credito`() {
        val noCartao = ContaDaForma.aoEscolherConta(saida, "cartao", contas)
        assertEquals(FormaTransacao.CREDITO, noCartao.forma)
        // Na conta corrente, a forma escolhida fica como estava.
        assertEquals(FormaTransacao.PIX, ContaDaForma.aoEscolherConta(saida, Fabrica.inter.id, contas).forma)
    }

    @Test
    fun `entrada e transferencia nao ficam no credito`() {
        val transferencia =
            FormularioLancamento(
                tipo = TipoLancamento.TRANSFERENCIA,
                contaId = Fabrica.inter.id,
            ).comForma(FormaTransacao.CREDITO)
        assertEquals(FormaTransacao.PIX, ContaDaForma.ajustar(transferencia, contas).forma)
        val entrada = FormularioLancamento(tipo = TipoLancamento.ENTRADA, contaId = Fabrica.inter.id).comForma(FormaTransacao.CREDITO)
        assertEquals(FormaTransacao.PIX, ContaDaForma.ajustar(entrada, contas).forma)
    }
}
