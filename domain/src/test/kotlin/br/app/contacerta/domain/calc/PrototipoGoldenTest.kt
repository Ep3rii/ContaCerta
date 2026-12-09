package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * T059 / SC-002 — os indicadores do app coincidem, ao centavo, com os números produzidos pelo código do
 * próprio protótipo (`scripts/gerar-golden.mjs`), já ajustados pelas divergências decididas
 * (docs/referencia/README.md). Os totais por conta e a regra 50/30/20 do mesmo arquivo são verificados
 * nos testes das histórias que os implementam (US5 e US6).
 */
class PrototipoGoldenTest {
    private fun recurso(caminho: String): JsonObject {
        val texto = requireNotNull(javaClass.getResource(caminho)) { "recurso $caminho ausente" }.readText()
        return Json.parseToJsonElement(texto).jsonObject
    }

    private val categorias: Map<String, Categoria> = PrototipoLancamentos.categorias
    private val lancamentos: List<Lancamento> = PrototipoLancamentos.carregar()

    private val todasCategorias =
        lancamentos.map { it.categoriaId }.distinct().map { categorias[it] ?: Categoria(it, it, TipoCategoria.AMBOS) }

    @Test
    fun `cada periodo do protótipo coincide ao centavo`() {
        val periodos = recurso("/golden/resumos.json")["periodos"]!!.jsonArray
        assertTrue(periodos.size >= 5, "massa de referência pequena demais")
        periodos.forEach { e ->
            val p = e.jsonObject
            val periodo = Periodo(p["mes"]!!.jsonPrimitive.int, p["ano"]!!.jsonPrimitive.int)
            val esperado = p["esperado"]!!.jsonObject

            fun c(k: String) = Money(esperado[k]!!.jsonPrimitive.long)
            val rotulo = periodo.rotulo()

            val r = ResumoPeriodo.calcular(lancamentos, periodo)
            assertEquals(c("receitas"), r.receitas, "receitas $rotulo")
            assertEquals(c("despesas"), r.despesas, "despesas $rotulo")
            assertEquals(c("resultado"), r.resultado, "resultado $rotulo")
            assertEquals(c("transferido"), r.transferido, "transferido $rotulo")
            assertEquals(esperado["quantidade"]!!.jsonPrimitive.int, r.quantidade, "quantidade $rotulo")

            val cats = RankingCategorias.despesasPorCategoria(lancamentos, periodo, todasCategorias)
            val catsEsperadas =
                esperado["categorias"]!!.jsonArray.map {
                    it.jsonObject["nome"]!!.jsonPrimitive.content to Money(it.jsonObject["valor"]!!.jsonPrimitive.long)
                }
            assertEquals(catsEsperadas, cats.map { it.nome to it.valor }, "categorias $rotulo")

            // O protótipo mostra sempre os meses de um ano; no app, é o gráfico do ano inteiro.
            val gEsperado = esperado["graficoMensal"]!!.jsonObject
            val ano = gEsperado["ano"]!!.jsonPrimitive.int
            val grafico = GraficoDoPeriodo.deLancamentos(lancamentos, Periodo(0, ano))!!
            val mesesEsperados =
                gEsperado["meses"]!!.jsonArray.map {
                    val o = it.jsonObject
                    val receitas = Money(o["receitas"]!!.jsonPrimitive.long)
                    Triple(o["mes"]!!.jsonPrimitive.int, receitas, Money(o["despesas"]!!.jsonPrimitive.long))
                }
            assertEquals(mesesEsperados, grafico.barras.mapIndexed { i, b -> Triple(i + 1, b.receitas, b.despesas) }, "gráfico $rotulo")
        }
    }

    @Test
    fun `a divergencia D1 aparece so no transferido`() {
        val marco =
            recurso("/golden/resumos.json")["periodos"]!!.jsonArray.map { it.jsonObject }.single {
                it["mes"]!!.jsonPrimitive.int == 3 && it["ano"]!!.jsonPrimitive.int == 2026
            }
        val proto = marco["prototipo"]!!.jsonObject
        val esp = marco["esperado"]!!.jsonObject
        assertEquals(proto["receitas"], esp["receitas"])
        assertEquals(proto["despesas"], esp["despesas"])
        assertEquals(25_000, esp["transferido"]!!.jsonPrimitive.long - proto["transferido"]!!.jsonPrimitive.long)
    }
}
