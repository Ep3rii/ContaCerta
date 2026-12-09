package br.app.contacerta.data.files

import br.app.contacerta.data.files.Planilhas.esperadosCarteira
import br.app.contacerta.data.files.Planilhas.esperadosLancamentos
import br.app.contacerta.data.files.Planilhas.esperadosResumo
import br.app.contacerta.data.files.Planilhas.fixture
import br.app.contacerta.data.files.Planilhas.plano
import br.app.contacerta.data.files.Planilhas.vistos
import br.app.contacerta.domain.importacao.Celula
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** T088 — leitor de .xlsx: strings compartilhadas e inline, datas por estilo, streaming e cancelamento. */
@RunWith(RobolectricTestRunner::class)
class XlsxReaderTest {
    @get:Rule
    val pasta = TemporaryFolder()

    @Test
    fun `planilha gravada pelo Excel`() = conferirPlanilhaDeTeste("importacao-excel.xlsx")

    @Test
    fun `planilha gravada pelo SheetJS do prototipo`() = conferirPlanilhaDeTeste("importacao-sheetjs.xlsx")

    private fun conferirPlanilhaDeTeste(nome: String) {
        val p = plano(fixture(nome))
        assertEquals(listOf("Lançamentos", "Carteira", "Resumo"), p.resumo.abasLidas)
        assertEquals(listOf("Vazia"), p.resumo.abasIgnoradas)
        assertEquals(2, p.resumo.semData)
        assertEquals(1, p.resumo.semValor)
        assertEquals(1, p.resumo.invalidas)
        assertEquals(1, p.resumo.duplicados)
        assertEquals(esperadosLancamentos + esperadosCarteira + esperadosResumo, vistos(p))
    }

    @Test
    fun `planilha do golden test coincide com a leitura do prototipo`() {
        val json = Json.parseToJsonElement(fixture("planilha-teste.lancamentos.json").readText()).jsonObject
        val p = plano(fixture("planilha-teste.xlsx"))
        assertEquals(json["abasLidas"]!!.jsonArray.map { it.jsonPrimitive.content }, p.resumo.abasLidas)
        assertEquals(json["linhasSemData"]!!.jsonPrimitive.long.toInt(), p.resumo.semData)
        val esperado =
            json["lancamentos"]!!.jsonArray.map { e ->
                val o = e.jsonObject

                fun s(k: String) = o[k]!!.jsonPrimitive.content

                fun v(k: String) = o[k]!!.jsonPrimitive.long
                Planilhas.Visto(
                    LocalDate.parse(s("data")),
                    s("conta"),
                    s("descricao"),
                    s("categoria"),
                    s("subcategoria"),
                    s("grupo"),
                    v("entrada"),
                    v("saida"),
                    v("transfEntrada"),
                    v("transfSaida"),
                    s("contaVinculada"),
                )
            }
        // O protótipo não descarta duplicados; o app, no modo acrescentar, sim (I3). Compara sem essa regra.
        val todos = plano(fixture("planilha-teste.xlsx"), modo = br.app.contacerta.domain.importacao.ModoImportacao.SUBSTITUIR)
        assertEquals(esperado, vistos(todos))
        assertTrue(p.resumo.importados <= esperado.size)
    }

    @Test
    fun `cabecalho fora da primeira linha torna a aba invalida`() {
        LeitorPlanilha.abrir(fixture("importacao-excel.xlsx"), "x.xlsx").use { a ->
            val resumo = a.abas.single { it.nome == "Resumo" }
            assertEquals(listOf(Celula.Texto("Resumo de 2026")), resumo.linhas.first())
            assertTrue(a.abas.single { it.nome == "Vazia" }.linhas.none())
        }
    }

    @Test
    fun `formatos de data personalizados`() {
        assertTrue(XlsxReader.formatoEhData("dd/mm/yyyy"))
        assertTrue(XlsxReader.formatoEhData("""[$-416]d\ mmm\ yy;@"""))
        assertTrue(!XlsxReader.formatoEhData("#,##0.00"))
        assertTrue(!XlsxReader.formatoEhData("\"R$\" #,##0.00"))
        assertTrue(!XlsxReader.formatoEhData("[Red]0.00"))
        assertEquals(0, XlsxReader.indiceColuna("A1"))
        assertEquals(27, XlsxReader.indiceColuna("AB12"))
        assertEquals(null, XlsxReader.indiceColuna("12"))
    }

    @Test
    fun `arquivo corrompido nao e lido`() {
        assertFailsWith<ArquivoIlegivelException> { LeitorPlanilha.abrir(fixture("importacao-corrompido.xlsx"), "x.xlsx") }
    }

    @Test
    fun `50 mil linhas em streaming e leitura parcial sob demanda`() {
        val arquivo = pasta.newFile("grande.xlsx")
        arquivo.outputStream().use { XlsxWriter.escrever(it, Planilhas.linhasGeradas(50_000)) }
        val p = plano(arquivo)
        assertEquals(50_000, p.resumo.importados)
        assertEquals(listOf("Lançamentos"), p.resumo.abasLidas)
        // Ler só o começo não percorre o arquivo inteiro.
        LeitorPlanilha.abrir(arquivo, "grande.xlsx").use { a -> assertEquals(3, a.abas.single().linhas.take(3).count()) }
    }

    @Test
    fun `leitura cancelada para no meio`() {
        val arquivo = pasta.newFile("medio.xlsx")
        arquivo.outputStream().use { XlsxWriter.escrever(it, Planilhas.linhasGeradas(5_000)) }
        runBlocking {
            LeitorPlanilha.abrir(arquivo, "medio.xlsx").use { a ->
                var avisos = 0
                val tarefa =
                    async {
                        lerPlanilha(a) {
                            avisos++
                            if (avisos == 1) throw CancellationException("cancelado pelo usuário")
                        }
                    }
                yield()
                assertFailsWith<CancellationException> { tarefa.await() }
                assertEquals(1, avisos)
            }
        }
    }
}
