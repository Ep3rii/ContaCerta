package br.app.contacerta.data.files

import br.app.contacerta.domain.importacao.Celula
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.relatorio.CelulaRelatorio
import br.app.contacerta.domain.relatorio.DocumentoRelatorio
import br.app.contacerta.domain.relatorio.SecaoRelatorio
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/** Relatório em .xlsx (spec 014, US4): uma aba por seção, lida de volta pelo leitor do próprio app. */
@RunWith(RobolectricTestRunner::class)
class XlsxRelatorioWriterTest {
    @get:Rule
    val pasta = TemporaryFolder()

    private val documento =
        DocumentoRelatorio(
            "Relatório ContaCerta: Março de 2026",
            "Gerado em 02/04/2026 às 09:05",
            listOf(
                SecaoRelatorio(
                    "Resumo",
                    listOf("Item", "No período"),
                    listOf(listOf(CelulaRelatorio.Texto("Receitas"), CelulaRelatorio.Valor(Money(600_000)))),
                ),
                SecaoRelatorio(
                    "Compromissos dos próximos meses: abril",
                    listOf("Data", "Descrição", "Valor"),
                    listOf(
                        listOf(
                            CelulaRelatorio.Data(LocalDate(2026, 4, 10)),
                            CelulaRelatorio.Texto("TV <3/3> & cia"),
                            CelulaRelatorio.Valor(Money(50_000)),
                        ),
                    ),
                ),
            ),
        )

    private fun abas(): Map<String, List<List<Celula>>> {
        val arquivo = pasta.newFile("relatorio.xlsx")
        arquivo.outputStream().use { XlsxRelatorioWriter.escrever(it, documento) }
        return XlsxReader.abrir(arquivo).use { p -> p.abas.associate { a -> a.nome to a.linhas.toList() } }
    }

    @Test
    fun `uma aba por secao, com nome valido e titulo na primeira`() {
        val abas = abas()
        assertEquals(listOf("Resumo", "Compromissos dos próximos meses"), abas.keys.toList())
        val resumo = abas.getValue("Resumo")
        assertEquals(Celula.Texto("Relatório ContaCerta: Março de 2026"), resumo[0][0])
        assertEquals(listOf(Celula.Texto("Item"), Celula.Texto("No período")), resumo[2])
        assertEquals(Celula.Texto("Receitas"), resumo[3][0])
        assertEquals(6000.0, (resumo[3][1] as Celula.Numero).valor, 0.001)
    }

    @Test
    fun `data, texto com caracteres especiais e valor`() {
        val linha = abas().getValue("Compromissos dos próximos meses")[1]
        assertEquals(Celula.Texto("TV <3/3> & cia"), linha[1])
        assertEquals(500.0, (linha[2] as Celula.Numero).valor, 0.001)
    }
}
