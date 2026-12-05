package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.seed.ListaSugerida
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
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

    private val categorias: Map<String, Categoria> =
        ListaSugerida.gerar { "id" }.categorias.associate { it.nome to it.copy(id = it.nome) }

    private val lancamentos: List<Lancamento> =
        recurso("/fixtures/planilha-teste.lancamentos.json")["lancamentos"]!!.jsonArray.mapIndexed { i, e ->
            val o = e.jsonObject

            fun s(k: String) = o[k]!!.jsonPrimitive.content

            fun m(k: String) = Money(o[k]!!.jsonPrimitive.long)
            val nomeCategoria = s("categoria")
            val categoria = categorias[nomeCategoria] ?: Categoria(nomeCategoria, nomeCategoria, TipoCategoria.AMBOS)
            val base =
                Lancamento(
                    id = "l$i",
                    data = LocalDate.parse(s("data")),
                    tipo = TipoLancamento.SAIDA,
                    contaId = s("conta"),
                    descricao = s("descricao"),
                    categoriaId = nomeCategoria,
                    grupoId = s("grupo"),
                    entrada = m("entrada"),
                    saida = m("saida"),
                    transfEntrada = m("transfEntrada"),
                    transfSaida = m("transfSaida"),
                )
            val materializado = TransferenciaRule.materializar(base, categoria)
            assertEquals(o["ehTransferencia"]!!.jsonPrimitive.boolean, materializado.ehTransferencia, "regra T1 na linha $i")
            materializado
        }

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

            val grafico = GraficoMensal.calcular(lancamentos, periodo)!!
            val gEsperado = esperado["graficoMensal"]!!.jsonObject
            assertEquals(gEsperado["ano"]!!.jsonPrimitive.int, grafico.ano, "ano do gráfico $rotulo")
            val mesesEsperados =
                gEsperado["meses"]!!.jsonArray.map {
                    val o = it.jsonObject
                    val receitas = Money(o["receitas"]!!.jsonPrimitive.long)
                    Triple(o["mes"]!!.jsonPrimitive.int, receitas, Money(o["despesas"]!!.jsonPrimitive.long))
                }
            assertEquals(mesesEsperados, grafico.meses.map { Triple(it.mes, it.receitas, it.despesas) }, "gráfico $rotulo")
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
