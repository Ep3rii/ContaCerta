package br.app.contacerta.data.files

import androidx.test.ext.junit.runners.AndroidJUnit4
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.relatorio.CelulaRelatorio
import br.app.contacerta.domain.relatorio.DocumentoRelatorio
import br.app.contacerta.domain.relatorio.SecaoRelatorio
import kotlinx.datetime.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Relatório em PDF (spec 014, US4): arquivo PDF válido, com a lista longa continuando em outras páginas. */
@RunWith(AndroidJUnit4::class)
class PdfRelatorioWriterTest {
    private fun documento(linhas: Int) =
        DocumentoRelatorio(
            "Relatório ContaCerta: Março de 2026",
            "Gerado em 02/04/2026 às 09:05",
            listOf(
                SecaoRelatorio(
                    "Resumo",
                    listOf("Item", "No período"),
                    listOf(listOf(CelulaRelatorio.Texto("Receitas"), CelulaRelatorio.Valor(Money(1)))),
                ),
                SecaoRelatorio(
                    "Lançamentos",
                    listOf("Data", "Descrição", "Valor"),
                    (1..linhas).map {
                        listOf(
                            CelulaRelatorio.Data(LocalDate(2026, 3, 1 + it % 28)),
                            CelulaRelatorio.Texto("Lançamento com uma descrição bem comprida número $it"),
                            CelulaRelatorio.Valor(Money(it * 1_000L)),
                        )
                    },
                ),
            ),
        )

    @Test
    fun gera_pdf_de_uma_pagina_com_pouca_coisa() {
        val saida = ByteArrayOutputStream()
        assertEquals(1, PdfRelatorioWriter.escrever(saida, documento(3)))
        assertTrue(saida.toByteArray().decodeToString(0, 5) == "%PDF-")
    }

    @Test
    fun lista_de_300_lancamentos_continua_em_outras_paginas() {
        val saida = ByteArrayOutputStream()
        val paginas = PdfRelatorioWriter.escrever(saida, documento(300))
        assertTrue(paginas >= 6, "300 linhas de 14 pontos não cabem em menos de 6 páginas A4 (deu $paginas)")
    }
}
