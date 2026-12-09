package br.app.contacerta.data.files

import br.app.contacerta.data.files.Planilhas.plano
import br.app.contacerta.domain.exportacao.LinhaExportacao
import br.app.contacerta.domain.importacao.Celula
import br.app.contacerta.domain.importacao.DedupeKey
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipFile
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** T090 — CSV e XLSX exportados (FR-024, SC-004) e ida e volta sem perdas. */
@RunWith(RobolectricTestRunner::class)
class ExportacaoTest {
    @get:Rule
    val pasta = TemporaryFolder()

    private val mercado =
        LinhaExportacao(
            LocalDate(2026, 3, 10),
            "Nubank",
            "Supermercado; \"Pão\"",
            "Alimentação",
            "Mercado",
            Money.ZERO,
            Money(123_456),
            Money.ZERO,
            Money.ZERO,
            "",
            "Necessidades",
        )
    private val transferenciaSaida =
        LinhaExportacao(
            LocalDate(2026, 3, 11),
            "Inter",
            "Reserva",
            "TRANSF SAIDA",
            "",
            Money.ZERO,
            Money.ZERO,
            Money.ZERO,
            Money(50_000),
            "Nubank",
            "Transferência",
        )
    private val transferenciaEntrada =
        transferenciaSaida.copy(
            conta = "Nubank",
            categoria = "TRANSF ENTRADA",
            transfEntrada = Money(50_000),
            transfSaida = Money.ZERO,
            contaVinculada = "Inter",
        )

    @Test
    fun `csv para o Excel pt-BR`() {
        val bytes =
            ByteArrayOutputStream().also {
                CsvWriter.escrever(it, sequenceOf(mercado, transferenciaSaida, transferenciaEntrada))
            }.toByteArray()
        assertTrue(bytes.take(3) == listOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()), "BOM UTF-8")
        val texto = bytes.drop(3).toByteArray().toString(Charsets.UTF_8)
        val linhas = texto.split("\r\n")
        assertEquals(
            "Data;Conta;Descrição;Categoria;Subcategoria;Entrada;Saída;Transf Entrada;Transf Saída;Conta Vinculada;" +
                "Grupo 50/30/20;Forma de transação;Parcela",
            linhas[0],
        )
        assertEquals("10/03/2026;Nubank;\"Supermercado; \"\"Pão\"\"\";Alimentação;Mercado;;1234,56;;;;Necessidades;;", linhas[1])
        assertEquals("11/03/2026;Inter;Reserva;TRANSF SAIDA;;;;;500,00;Nubank;Transferência;;", linhas[2])
        assertEquals("11/03/2026;Nubank;Reserva;TRANSF ENTRADA;;;;500,00;;Inter;Transferência;;", linhas[3])
        assertEquals("", linhas.last(), "termina com CRLF")
        assertTrue(!texto.replace("\r\n", "").contains('\n'), "só CRLF")
    }

    @Test
    fun `xlsx com datas, numeros e cabecalho congelado`() {
        val arquivo = pasta.newFile("export.xlsx")
        arquivo.outputStream().use { XlsxWriter.escrever(it, sequenceOf(mercado, transferenciaSaida)) }
        ZipFile(arquivo).use { z ->
            val aba = z.getInputStream(z.getEntry("xl/worksheets/sheet1.xml")).readBytes().toString(Charsets.UTF_8)
            assertTrue(aba.contains("state=\"frozen\""))
            assertTrue(aba.contains("<c r=\"G2\" s=\"2\"><v>1234.56</v></c>"))
            val estilos = z.getInputStream(z.getEntry("xl/styles.xml")).readBytes().toString(Charsets.UTF_8)
            assertTrue(estilos.contains("formatCode=\"dd/mm/yyyy\""))
            assertTrue(estilos.contains("<b/>"))
        }
        LeitorPlanilha.abrir(arquivo, "export.xlsx").use { a ->
            val aba = a.abas.single()
            assertEquals("Lançamentos", aba.nome)
            val linhas = aba.linhas.toList()
            assertEquals(LinhaExportacao.CABECALHO.map { Celula.Texto(it) }, linhas[0])
            assertEquals(Celula.Data(LocalDate(2026, 3, 10)), linhas[1][0])
            assertEquals(Celula.Texto("Supermercado; \"Pão\""), linhas[1][2])
            assertEquals(Celula.Numero(1234.56), linhas[1][6])
            assertEquals(Celula.Vazia, linhas[1][5])
        }
        assertEquals(46091, XlsxWriter.serial(LocalDate(2026, 3, 10)))
        assertEquals("AA7", XlsxWriter.ref(26, 7))
        assertEquals("a &amp; b &lt;c&gt; &quot;d&quot;", XlsxWriter.escapar("a & b <c> \"d\"\u0001"))
    }

    @Test
    fun `ida e volta em csv e xlsx reimporta 0 lancamentos`() {
        val linhas = Planilhas.linhasGeradas(2_000).toList() + listOf(mercado, transferenciaSaida, transferenciaEntrada)
        val chaves =
            linhas.map { DedupeKey.gerar(it.data, it.conta, it.descricao, it.entrada, it.saida, it.transfEntrada, it.transfSaida) }.toSet()
        listOf<Pair<String, (java.io.OutputStream) -> Unit>>(
            "ida.csv" to { out -> CsvWriter.escrever(out, linhas.asSequence()) },
            "ida.xlsx" to { out -> XlsxWriter.escrever(out, linhas.asSequence()) },
        ).forEach { (nome, gravar) ->
            val arquivo = File(pasta.root, nome).apply { outputStream().use(gravar) }
            val primeira = plano(arquivo)
            assertEquals(linhas.size, primeira.resumo.importados, "$nome: tudo é lido")
            assertEquals(
                chaves,
                primeira.lancamentos.map { l ->
                    val conta = primeira.novasContas.single { it.id == l.contaId }.nome
                    DedupeKey.gerar(l.data, conta, l.descricao, l.entrada, l.saida, l.transfEntrada, l.transfSaida)
                }.toSet(),
                "$nome: sem perdas",
            )
            val segunda = plano(arquivo, atual = Planilhas.vazio.copy(chaves = chaves))
            assertEquals(0, segunda.resumo.importados, "$nome: reimportar")
            assertEquals(linhas.size, segunda.resumo.duplicados, "$nome: todos duplicados")
        }
    }
}
