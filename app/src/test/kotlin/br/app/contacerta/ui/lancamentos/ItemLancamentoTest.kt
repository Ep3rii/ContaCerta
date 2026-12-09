package br.app.contacerta.ui.lancamentos

import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.testutil.Dados
import kotlinx.datetime.LocalDate
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Conversão de um lançamento na linha da lista. */
class ItemLancamentoTest {
    private val hoje = LocalDate(2026, 3, 15)
    private val nomesContas = mapOf(Dados.nubank.id to "Nubank", Dados.inter.id to "Inter")
    private val nomesCategorias = mapOf(Dados.alimentacao.id to "Alimentação")

    @Test
    fun `transferencia mostra origem e destino nos dois lados, futuro e misto`() {
        val saida =
            LancamentosViewModel.paraItem(
                lancamentoDeTeste(
                    "s",
                    ts = 500_00,
                    tid = "t",
                    conta = Dados.inter.id,
                    vinc = Dados.nubank.id,
                    tipo = TipoLancamento.TRANSFERENCIA,
                ),
                nomesContas,
                nomesCategorias,
                hoje,
            )
        assertEquals(TipoItem.TRANSFERENCIA, saida.tipo)
        assertEquals("Inter" to "Nubank", saida.transferenciaDePara)
        assertEquals(Money(500_00), saida.valor)
        val entrada =
            LancamentosViewModel.paraItem(
                lancamentoDeTeste(
                    "e",
                    te = 500_00,
                    tid = "t",
                    conta = Dados.nubank.id,
                    vinc = Dados.inter.id,
                    tipo = TipoLancamento.TRANSFERENCIA,
                ),
                nomesContas,
                nomesCategorias,
                hoje,
            )
        assertEquals("Inter" to "Nubank", entrada.transferenciaDePara)
        assertTrue(
            LancamentosViewModel.paraItem(
                lancamentoDeTeste("f", data = LocalDate(2026, 3, 25), saida = 1),
                nomesContas,
                nomesCategorias,
                hoje,
            ).futuro,
        )
        val r =
            LancamentosViewModel.paraItem(
                lancamentoDeTeste("r", entrada = 100_00, tipo = TipoLancamento.ENTRADA),
                nomesContas,
                nomesCategorias,
                hoje,
            )
        assertEquals(TipoItem.ENTRADA, r.tipo)
        assertEquals("Alimentação • Nubank", r.detalhe)
        val m =
            LancamentosViewModel.paraItem(
                lancamentoDeTeste("m", entrada = 5_00, saida = 7_00, tipo = TipoLancamento.MISTO),
                nomesContas,
                nomesCategorias,
                hoje,
            )
        assertEquals(Money(-2_00), m.valor)
    }

    @Test
    fun `no extrato de um banco o nome da conta nao se repete na linha`() {
        val l = lancamentoDeTeste("a", saida = 10_00).copy(categoriaId = Dados.alimentacao.id)
        assertEquals("Alimentação • Nubank", LancamentosViewModel.paraItem(l, nomesContas, nomesCategorias, hoje).detalhe)
        assertEquals("Alimentação", LancamentosViewModel.paraItem(l, nomesContas, nomesCategorias, hoje, semConta = true).detalhe)
    }
}
