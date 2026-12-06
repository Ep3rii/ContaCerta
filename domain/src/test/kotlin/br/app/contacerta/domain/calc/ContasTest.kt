package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.test.Test
import kotlin.test.assertEquals

/** T107 — regras S1 (saldo atual) e C1 (por conta e período). */
class ContasTest {
    private val hoje = LocalDate(2026, 3, 15)
    private val carteira = Conta("cart", "Carteira", TipoConta.CARTEIRA, saldoInicial = Money(100_00), cor = 0, icone = "carteira")

    private fun l(
        id: String,
        data: LocalDate = LocalDate(2026, 3, 10),
        conta: String = "cart",
        entrada: Long = 0,
        saida: Long = 0,
        te: Long = 0,
        ts: Long = 0,
        transf: Boolean = te > 0 || ts > 0,
    ) = Lancamento(
        id,
        data,
        TipoLancamento.SAIDA,
        conta,
        null,
        "x",
        "cat",
        null,
        "g",
        entrada = Money(entrada),
        saida = Money(saida),
        transfEntrada = Money(te),
        transfSaida = Money(ts),
        ehTransferencia = transf,
    )

    @Test
    fun `cenario do quickstart - carteira com 100 e saida de 30 fica com 70`() {
        assertEquals(Money(70_00), SaldoConta.calcular(carteira, listOf(l("a", saida = 30_00)), hoje))
    }

    @Test
    fun `saldo atual ignora datas futuras e outras contas e soma transferencias`() {
        val ls =
            listOf(
                l("e", entrada = 50_00),
                l("s", saida = 20_00),
                l("r", te = 10_00),
                l("v", ts = 5_00),
                l("hoje", data = hoje, saida = 1_00),
                l("futuro", data = LocalDate(2026, 3, 16), saida = 999_00),
                l("outra", conta = "bb", entrada = 1_000_00),
                // T2: Entrada/Saída de um lançamento de transferência também movem o saldo.
                l("t2", saida = 3_00, transf = true),
            )
        assertEquals(Money(100_00 + 50_00 - 20_00 + 10_00 - 5_00 - 1_00 - 3_00), SaldoConta.calcular(carteira, ls, hoje))
        assertEquals(Money(-50), SaldoConta.calcular(carteira.copy(saldoInicial = Money(-50)), emptyList(), hoje))
    }

    @Test
    fun `resumo por conta no periodo inclui futuros e separa transferencias`() {
        val ls =
            listOf(
                l("e", entrada = 50_00),
                l("s", saida = 20_00),
                l("f", data = LocalDate(2026, 3, 30), saida = 7_00),
                l("r", te = 10_00),
                l("t2", entrada = 4_00, transf = true),
                l("fora", data = LocalDate(2026, 2, 1), saida = 1_00),
                l("bb", conta = "bb", saida = 2_00),
            )
        val r = ResumoPorConta.calcular(ls, Periodo(3, 2026))
        val cart = r.getValue("cart")
        assertEquals(Money(50_00), cart.entradas)
        assertEquals(Money(27_00), cart.saidas)
        assertEquals(Money(14_00), cart.recebidas)
        assertEquals(Money.ZERO, cart.enviadas)
        assertEquals(Money(23_00), cart.resultado)
        assertEquals(5, cart.quantidade)
        val total = ResumoPorConta.consolidar(r.values)
        assertEquals(Money(29_00), total.saidas)
        assertEquals(6, total.quantidade)
    }

    @Test
    fun `por conta coincide com o golden do prototipo`() {
        val golden = Json.parseToJsonElement(requireNotNull(javaClass.getResource("/golden/resumos.json")).readText()).jsonObject
        val lancamentos = PrototipoLancamentos.carregar()
        golden["periodos"]!!.jsonArray.map { it.jsonObject }.forEach { p ->
            val periodo = Periodo(p["mes"]!!.jsonPrimitive.int, p["ano"]!!.jsonPrimitive.int)
            val calculado = ResumoPorConta.calcular(lancamentos, periodo)
            p["esperado"]!!.jsonObject["contas"]!!.jsonArray.map { it.jsonObject }.forEach { c ->
                val nome = c["conta"]!!.jsonPrimitive.content
                val r = calculado[nome] ?: ResumoConta(nome)

                fun v(k: String) = Money(c[k]!!.jsonPrimitive.long)
                val rotulo = "$nome em ${periodo.rotulo()}"
                assertEquals(v("entradas"), r.entradas, "entradas $rotulo")
                assertEquals(v("saidas"), r.saidas, "saídas $rotulo")
                assertEquals(v("resultado"), r.resultado, "resultado $rotulo")
                assertEquals(v("transfRecebidas"), r.recebidas, "recebidas $rotulo")
                assertEquals(v("transfEnviadas"), r.enviadas, "enviadas $rotulo")
                assertEquals(c["quantidade"]!!.jsonPrimitive.int, r.quantidade, "quantidade $rotulo")
            }
        }
    }
}
