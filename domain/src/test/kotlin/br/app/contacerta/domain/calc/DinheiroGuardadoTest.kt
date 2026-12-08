package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.testutil.Fabrica
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec 005, US2: transferências para Poupança ou Investimento contam como Futuro. */
class DinheiroGuardadoTest {
    private val corrente = Fabrica.nubank
    private val poupanca = Fabrica.inter.copy(tipo = TipoConta.POUPANCA)
    private val investimento = Fabrica.bb.copy(tipo = TipoConta.INVESTIMENTO)
    private val contas = listOf(corrente, poupanca, investimento)
    private val grupos = listOf(Grupo("fut", "Futuro financeiro", FaixaRegra.FUTURO))

    private fun transferir(
        de: Conta,
        para: Conta,
        valor: Long,
    ): List<Lancamento> =
        listOf(
            Fabrica.lancamento(conta = de, transfSaida = valor).copy(ehTransferencia = true),
            Fabrica.lancamento(conta = para, transfEntrada = valor).copy(ehTransferencia = true),
        )

    private fun guardado(lancamentos: List<Lancamento>): Money = DinheiroGuardado.calcular(lancamentos, Periodo.TODOS, contas)

    private fun futuro(
        despesas: Long,
        guardado: Long,
    ): ResultadoRegra = Regra503020.calcular(Money(1_000_00), mapOf("fut" to Money(despesas)), grupos, ConfigUsuario(), Money(guardado))

    @Test
    fun `guardar soma, resgatar desconta e mover entre contas de guardar nao muda nada`() {
        assertEquals(Money(300_00), guardado(transferir(corrente, poupanca, 300_00)))
        assertEquals(Money(200_00), guardado(transferir(corrente, poupanca, 300_00) + transferir(poupanca, corrente, 100_00)))
        assertEquals(Money.ZERO, guardado(transferir(poupanca, investimento, 300_00)))
    }

    @Test
    fun `entrada comum numa poupanca nao e dinheiro guardado`() {
        assertEquals(Money.ZERO, guardado(listOf(Fabrica.lancamento(conta = poupanca, entrada = 50_00))))
    }

    @Test
    fun `futuro soma despesas e dinheiro guardado, e nunca fica negativo`() {
        assertEquals(Money(250_00), futuro(50_00, 200_00).faixa(FaixaRegra.FUTURO)?.realizado)
        assertEquals(true, futuro(50_00, 200_00).faixa(FaixaRegra.FUTURO)?.dentroDaMeta)
        assertEquals(Money.ZERO, futuro(50_00, -200_00).faixa(FaixaRegra.FUTURO)?.realizado)
    }

    @Test
    fun `total destinado soma o guardado as despesas, sem mudar o que foi gasto`() {
        assertEquals(Money(700_00), futuro(50_00, 200_00).totalDestinado(Money(500_00)))
        assertEquals(Money(450_00), futuro(50_00, -200_00).totalDestinado(Money(500_00)))
    }
}
