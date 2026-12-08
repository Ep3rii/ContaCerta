package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.seed.ListaSugerida
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** T120 — regra M1: base nas receitas, faixas por grupo, ≤/≥ meta e sem receitas. */
class Regra503020Test {
    private val grupos =
        listOf(
            Grupo("nec", "Necessidades", FaixaRegra.NECESSIDADES),
            Grupo("div", "Dívida", FaixaRegra.NECESSIDADES),
            Grupo("des", "Desejos", FaixaRegra.DESEJOS),
            Grupo("fut", "Futuro financeiro", FaixaRegra.FUTURO),
            Grupo("out", "A classificar", FaixaRegra.NENHUMA),
        )
    private val padrao = ConfigUsuario()

    @Test
    fun `cenario do quickstart - 60, 20 e 10 por cento`() {
        val r =
            Regra503020.calcular(
                Money(10_000_00),
                mapOf(
                    "nec" to Money(5_000_00),
                    "div" to Money(1_000_00),
                    "des" to Money(2_000_00),
                    "fut" to Money(1_000_00),
                    "out" to Money(9_99),
                ),
                grupos,
                padrao,
            )
        val nec = r.faixa(FaixaRegra.NECESSIDADES)!!
        assertEquals(Money(6_000_00), nec.realizado, "Necessidades + Dívida")
        assertFalse(nec.dentroDaMeta)
        assertTrue(r.faixa(FaixaRegra.DESEJOS)!!.dentroDaMeta)
        val fut = r.faixa(FaixaRegra.FUTURO)!!
        assertFalse(fut.dentroDaMeta)
        assertEquals("60%", br.app.contacerta.domain.format.PercentualBr.formatar(nec.realizado, r.receitas))
        assertEquals(listOf(50, 30, 20), r.faixas.map { it.meta })
    }

    @Test
    fun `limites exatos contam como dentro da meta`() {
        val r =
            Regra503020.calcular(
                Money(1_000_00),
                mapOf("nec" to Money(500_00), "des" to Money(300_00), "fut" to Money(200_00)),
                grupos,
                padrao,
            )
        assertTrue(r.faixas.all { it.dentroDaMeta })
        val umCentavo = Regra503020.calcular(Money(1_000_00), mapOf("nec" to Money(500_01), "fut" to Money(199_99)), grupos, padrao)
        assertFalse(umCentavo.faixa(FaixaRegra.NECESSIDADES)!!.dentroDaMeta)
        assertFalse(umCentavo.faixa(FaixaRegra.FUTURO)!!.dentroDaMeta)
    }

    @Test
    fun `sem receitas nao calcula e metas configuradas mudam o resultado`() {
        val semReceitas = Regra503020.calcular(Money.ZERO, mapOf("nec" to Money(100)), grupos, padrao)
        assertTrue(semReceitas.semReceitas)
        assertTrue(semReceitas.faixas.isEmpty())
        val metas = ConfigUsuario(60, 20, 20)
        val r = Regra503020.calcular(Money(10_000_00), mapOf("nec" to Money(6_000_00), "des" to Money(2_000_00)), grupos, metas)
        assertTrue(r.faixa(FaixaRegra.NECESSIDADES)!!.dentroDaMeta)
        assertEquals(60, r.faixa(FaixaRegra.NECESSIDADES)!!.meta)
        assertEquals(0, Regra503020.meta(FaixaRegra.NENHUMA, metas))
    }

    @Test
    fun `coincide com o prototipo em todos os periodos do golden`() {
        val golden = Json.parseToJsonElement(requireNotNull(javaClass.getResource("/golden/resumos.json")).readText()).jsonObject
        val lancamentos = PrototipoLancamentos.carregar()
        val gruposPorNome = lancamentos.map { it.grupoId }.distinct().map { Grupo(it, it, ListaSugerida.faixaDoGrupo(it)) }
        golden["periodos"]!!.jsonArray.map { it.jsonObject }.forEach { p ->
            val periodo = Periodo(p["mes"]!!.jsonPrimitive.int, p["ano"]!!.jsonPrimitive.int)
            val esperado = p["esperado"]!!.jsonObject["regra"]!!.jsonObject
            val receitas = ResumoPeriodo.calcular(lancamentos, periodo).receitas
            val porGrupo = Regra503020.despesasPorGrupo(lancamentos, periodo)
            // O protótipo soma as faixas mesmo sem receitas; aqui a conferência usa uma base positiva.
            val r = Regra503020.calcular(if (receitas.isPositive) receitas else Money(1), porGrupo, gruposPorNome, padrao)
            val rotulo = periodo.rotulo()
            assertEquals(
                Money(esperado["necessidades"]!!.jsonPrimitive.long),
                r.faixa(FaixaRegra.NECESSIDADES)!!.realizado,
                "necessidades $rotulo",
            )
            assertEquals(Money(esperado["desejos"]!!.jsonPrimitive.long), r.faixa(FaixaRegra.DESEJOS)!!.realizado, "desejos $rotulo")
            assertEquals(Money(esperado["futuro"]!!.jsonPrimitive.long), r.faixa(FaixaRegra.FUTURO)!!.realizado, "futuro $rotulo")
        }
    }

    @Test
    fun `valor da meta e diferenca em centavos (spec 003)`() {
        val grupos =
            listOf(Grupo("n", "N", FaixaRegra.NECESSIDADES), Grupo("d", "D", FaixaRegra.DESEJOS), Grupo("f", "F", FaixaRegra.FUTURO))
        // Receitas de R$ 100,01: 50% = 50,005 (máximo 50,00), 30% = 30,003 e 20% = 20,002 (mínimo 20,01).
        val gastos = mapOf("n" to Money(50_01), "d" to Money(30_00), "f" to Money(20_00))
        val r = Regra503020.calcular(Money(100_01), gastos, grupos, ConfigUsuario())
        assertEquals(listOf(Money(50_00), Money(30_00), Money(20_01)), r.faixas.map(r::valorMeta))
        assertEquals(listOf(Money(1), Money.ZERO, Money(1)), r.faixas.map(r::diferenca))
    }
}
