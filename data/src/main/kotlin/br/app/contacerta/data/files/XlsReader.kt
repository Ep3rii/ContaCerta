package br.app.contacerta.data.files

import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.importacao.AbaPlanilha
import br.app.contacerta.domain.importacao.Celula
import org.apache.poi.EncryptedDocumentException
import org.apache.poi.hssf.OldExcelFormatException
import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.DateUtil
import org.apache.poi.ss.usermodel.Sheet
import java.io.File
import java.io.IOException

/**
 * Leitor de .xls (Excel 97–2003, BIFF8) com Apache POI HSSF (research R4, ADR 0003). O formato limita a aba
 * a 65.536 linhas, então a planilha inteira é carregada na memória.
 */
object XlsReader {
    /** Abre o .xls. @throws ArquivoIlegivelException se o arquivo estiver corrompido, cifrado ou for antigo demais. */
    fun abrir(arquivo: File): ArquivoPlanilha {
        val livro =
            try {
                arquivo.inputStream().use { HSSFWorkbook(it) }
            } catch (e: EncryptedDocumentException) {
                ilegivel("A planilha está protegida por senha.", e)
            } catch (e: OldExcelFormatException) {
                ilegivel("Versão do Excel antiga demais (anterior ao Excel 97).", e)
            } catch (e: IOException) {
                ilegivel(CORROMPIDO, e)
            } catch (e: IllegalArgumentException) {
                ilegivel(CORROMPIDO, e)
            }
        return ArquivoXls(livro)
    }

    private const val CORROMPIDO = "O arquivo .xls está corrompido."

    private fun ilegivel(
        mensagem: String,
        causa: Throwable,
    ): Nothing = throw ArquivoIlegivelException(mensagem, causa)

    private const val DIAS_1904 = 1462.0

    private class ArquivoXls(
        private val livro: HSSFWorkbook,
    ) : ArquivoPlanilha {
        private val data1904 = livro.internalWorkbook.isUsing1904DateWindowing

        override val abas: List<AbaPlanilha> =
            (0 until livro.numberOfSheets).map { i ->
                val aba = livro.getSheetAt(i)
                AbaPlanilha(livro.getSheetName(i), linhas(aba))
            }

        override fun close(): Unit = livro.close()

        private fun linhas(aba: Sheet): Sequence<List<Celula>> =
            sequence {
                if (aba.physicalNumberOfRows == 0) return@sequence
                for (r in 0..aba.lastRowNum) {
                    val linha = aba.getRow(r)
                    if (linha == null || linha.lastCellNum <= 0) {
                        yield(emptyList())
                        continue
                    }
                    yield(List(linha.lastCellNum.toInt()) { c -> linha.getCell(c)?.let { celula(it) } ?: Celula.Vazia })
                }
            }

        private fun celula(c: Cell): Celula {
            val tipo = if (c.cellType == CellType.FORMULA) c.cachedFormulaResultType else c.cellType
            return when (tipo) {
                CellType.STRING -> Celula.Texto(c.stringCellValue)
                CellType.NUMERIC -> numero(c)
                CellType.BOOLEAN -> Celula.Texto(if (c.booleanCellValue) "VERDADEIRO" else "FALSO")
                else -> Celula.Vazia
            }
        }

        private fun numero(c: Cell): Celula {
            val n = c.numericCellValue
            if (!DateUtil.isCellDateFormatted(c)) return Celula.Numero(n)
            val data = DataBr.deSerialExcel(if (data1904) n + DIAS_1904 else n) ?: return Celula.Numero(n)
            return Celula.Data(data)
        }
    }
}
