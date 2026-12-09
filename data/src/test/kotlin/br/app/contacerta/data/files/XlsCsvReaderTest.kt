package br.app.contacerta.data.files

import br.app.contacerta.data.files.Planilhas.esperadosCarteira
import br.app.contacerta.data.files.Planilhas.esperadosLancamentos
import br.app.contacerta.data.files.Planilhas.esperadosResumo
import br.app.contacerta.data.files.Planilhas.fixture
import br.app.contacerta.data.files.Planilhas.plano
import br.app.contacerta.data.files.Planilhas.vistos
import br.app.contacerta.domain.importacao.Celula
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** T089 — leitores de .xls (POI HSSF) e .csv (separador, BOM, aspas, Windows-1252). */
@RunWith(RobolectricTestRunner::class)
class XlsCsvReaderTest {
    @get:Rule
    val pasta = TemporaryFolder()

    @Test
    fun `xls gravado pelo Excel`() {
        val p = plano(fixture("importacao-excel.xls"))
        assertEquals(listOf("Lançamentos", "Carteira", "Resumo"), p.resumo.abasLidas)
        assertEquals(listOf("Vazia"), p.resumo.abasIgnoradas)
        assertEquals(2, p.resumo.semData)
        assertEquals(1, p.resumo.semValor)
        assertEquals(1, p.resumo.invalidas)
        assertEquals(esperadosLancamentos + esperadosCarteira + esperadosResumo, vistos(p))
    }

    @Test
    fun `csv com ponto e virgula e BOM, virgula com aspas, tab e Windows-1252`() {
        listOf(
            "importacao-ponto-e-virgula.csv",
            "importacao-virgula.csv",
            "importacao-tab.csv",
            "importacao-windows-1252.csv",
        ).forEach { nome ->
            val p = plano(fixture(nome))
            assertEquals(listOf(nome.removeSuffix(".csv")), p.resumo.abasLidas, nome)
            assertEquals(2, p.resumo.semData, nome)
            assertEquals(1, p.resumo.semValor, nome)
            assertEquals(1, p.resumo.invalidas, nome)
            assertEquals(1, p.resumo.duplicados, nome)
            assertEquals(esperadosLancamentos, vistos(p), nome)
        }
    }

    @Test
    fun `csv sem as colunas obrigatorias nao tem abas validas`() {
        assertTrue(plano(fixture("importacao-sem-abas-validas.csv")).resumo.semAbasValidas)
    }

    @Test
    fun `aspas com separador, aspas internas e quebra de linha no campo`() {
        val arquivo =
            csv(
                "Data;Descrição;Saída\r\n10/03/2026;\"Pão; leite e \"\"café\"\"\";\"1.234,56\"\n" +
                    "11/03/2026;\"Duas\nlinhas\";5\r12/03/2026;Fim;",
            )
        LeitorPlanilha.abrir(arquivo, "x.csv").use { a ->
            val linhas = a.abas.single().linhas.toList()
            assertEquals(4, linhas.size)
            assertEquals(Celula.Texto("Pão; leite e \"café\""), linhas[1][1])
            assertEquals(Celula.Texto("1.234,56"), linhas[1][2])
            assertEquals(Celula.Texto("Duas\nlinhas"), linhas[2][1])
            assertEquals(listOf(Celula.Texto("12/03/2026"), Celula.Texto("Fim"), Celula.Vazia), linhas[3])
        }
    }

    @Test
    fun `deteccao do separador e da codificacao`() {
        assertEquals(';', CsvReader.detectarSeparador("a;b,c;d".reader().buffered()))
        assertEquals(',', CsvReader.detectarSeparador("a,b,\"c;d;e\"".reader().buffered()))
        assertEquals('\t', CsvReader.detectarSeparador("a\tb\tc".reader().buffered()))
        assertEquals(';', CsvReader.detectarSeparador("sozinho".reader().buffered()))
        assertTrue(CsvReader.ehUtf8(fixture("importacao-ponto-e-virgula.csv")))
        assertTrue(!CsvReader.ehUtf8(fixture("importacao-windows-1252.csv")))
    }

    @Test
    fun `arquivo vazio e xls corrompido`() {
        assertTrue(plano(csv("")).resumo.semAbasValidas)
        val falso = pasta.newFile("falso.xls").apply { writeBytes(byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(), 1, 2, 3)) }
        assertFailsWith<ArquivoIlegivelException> { LeitorPlanilha.abrir(falso, "falso.xls") }
        val texto = pasta.newFile("texto.xlsx").apply { writeText("isto não é zip") }
        assertFailsWith<ArquivoIlegivelException> { LeitorPlanilha.abrir(texto, "texto.xlsx") }
    }

    private fun csv(conteudo: String): File = pasta.newFile().apply { writeText(conteudo, Charsets.UTF_8) }
}
