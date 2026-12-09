package br.app.contacerta.data.files

import br.app.contacerta.domain.exportacao.LinhaExportacao
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate
import java.io.OutputStream
import java.io.Writer
import java.math.BigDecimal
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Escritor mínimo de .xlsx (FR-024, research R5): uma aba "Lançamentos" com as colunas do CSV; datas como
 * células de data (`dd/mm/yyyy`), valores como números com formato `#,##0.00`, cabeçalho em negrito e
 * congelado, textos inline. Grava linha a linha, sem montar a planilha na memória.
 */
object XlsxWriter {
    private const val NOME_ABA = "Lançamentos"
    private const val ESTILO_DATA = 1
    private const val ESTILO_VALOR = 2
    private const val ESTILO_CABECALHO = 3
    private const val COLUNA_ENTRADA = 5
    private const val COLUNA_VINCULADA = 9
    private const val LETRAS = 26
    private val baseExcel = LocalDate(1899, 12, 30)

    /** Grava a planilha em [saida]. Não fecha o stream. */
    fun escrever(
        saida: OutputStream,
        linhas: Sequence<LinhaExportacao>,
    ) {
        val zip = ZipOutputStream(saida)
        val w = zip.writer(Charsets.UTF_8)

        fun parte(
            nome: String,
            conteudo: () -> Unit,
        ) {
            zip.putNextEntry(ZipEntry(nome))
            conteudo()
            w.flush()
            zip.closeEntry()
        }
        parte("[Content_Types].xml") { w.write(TIPOS) }
        parte("_rels/.rels") { w.write(RELS) }
        parte("xl/workbook.xml") { w.write(workbook()) }
        parte("xl/_rels/workbook.xml.rels") { w.write(RELS_WORKBOOK) }
        parte("xl/styles.xml") { w.write(ESTILOS) }
        parte("xl/worksheets/sheet1.xml") { aba(w, linhas) }
        zip.finish()
    }

    private fun aba(
        w: Writer,
        linhas: Sequence<LinhaExportacao>,
    ) {
        w.write(XML)
        w.write("<worksheet xmlns=\"$NS\"><sheetViews><sheetView workbookViewId=\"0\">")
        w.write("<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>")
        w.write("<cols><col min=\"1\" max=\"1\" width=\"12\" customWidth=\"1\"/>")
        w.write("<col min=\"3\" max=\"3\" width=\"40\" customWidth=\"1\"/></cols>")
        w.write("<sheetData><row r=\"1\">")
        LinhaExportacao.CABECALHO.forEachIndexed { i, nome -> texto(w, ref(i, 1), nome, ESTILO_CABECALHO) }
        w.write("</row>")
        var numero = 2
        linhas.forEach { l ->
            w.write("<row r=\"$numero\">")
            w.write("<c r=\"${ref(0, numero)}\" s=\"$ESTILO_DATA\"><v>${serial(l.data)}</v></c>")
            listOf(l.conta, l.descricao, l.categoria, l.subcategoria).forEachIndexed { i, t -> texto(w, ref(i + 1, numero), t) }
            l.valores.forEachIndexed { i, v -> valor(w, ref(i + COLUNA_ENTRADA, numero), v) }
            texto(w, ref(COLUNA_VINCULADA, numero), l.contaVinculada)
            listOf(l.grupo, l.forma, l.parcela).forEachIndexed { i, t -> texto(w, ref(COLUNA_VINCULADA + 1 + i, numero), t) }
            w.write("</row>")
            numero++
        }
        w.write("</sheetData></worksheet>")
    }

    /** Células vazias não são gravadas; o Excel as considera em branco. */
    private fun texto(
        w: Writer,
        ref: String,
        valor: String,
        estilo: Int = 0,
    ) {
        if (valor.isEmpty()) return
        val s = if (estilo != 0) " s=\"$estilo\"" else ""
        w.write("<c r=\"$ref\" t=\"inlineStr\"$s><is><t xml:space=\"preserve\">${escapar(valor)}</t></is></c>")
    }

    private fun valor(
        w: Writer,
        ref: String,
        valor: Money,
    ) {
        if (valor == Money.ZERO) return
        w.write("<c r=\"$ref\" s=\"$ESTILO_VALOR\"><v>${BigDecimal.valueOf(valor.cents, 2).toPlainString()}</v></c>")
    }

    /** Referência da célula: coluna 0 → "A", 26 → "AA". */
    internal fun ref(
        coluna: Int,
        linha: Int,
    ): String {
        var c = coluna + 1
        val letras = StringBuilder()
        while (c > 0) {
            letras.insert(0, 'A' + (c - 1) % LETRAS)
            c = (c - 1) / LETRAS
        }
        return "$letras$linha"
    }

    /** Data serial do Excel (sistema 1900), sem horário. */
    internal fun serial(data: LocalDate): Long = (data.toEpochDays() - baseExcel.toEpochDays()).toLong()

    /** Escapa os caracteres especiais do XML e remove os de controle, que o Excel recusa. */
    internal fun escapar(texto: String): String =
        buildString(texto.length) {
            for (ch in texto) {
                when {
                    ch == '&' -> append("&amp;")
                    ch == '<' -> append("&lt;")
                    ch == '>' -> append("&gt;")
                    ch == '"' -> append("&quot;")
                    ch < ' ' && ch != '\t' && ch != '\n' && ch != '\r' -> Unit
                    else -> append(ch)
                }
            }
        }

    private const val XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
    private const val NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val NS_PKG = "http://schemas.openxmlformats.org/package/2006/relationships"

    private const val TIPOS =
        XML +
            "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/xl/workbook.xml\" " +
            "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
            "<Override PartName=\"/xl/worksheets/sheet1.xml\" " +
            "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
            "<Override PartName=\"/xl/styles.xml\" " +
            "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
            "</Types>"

    private const val RELS =
        XML +
            "<Relationships xmlns=\"$NS_PKG\"><Relationship Id=\"rId1\" " +
            "Type=\"$NS_REL/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>"

    private const val RELS_WORKBOOK =
        XML +
            "<Relationships xmlns=\"$NS_PKG\">" +
            "<Relationship Id=\"rId1\" Type=\"$NS_REL/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
            "<Relationship Id=\"rId2\" Type=\"$NS_REL/styles\" Target=\"styles.xml\"/></Relationships>"

    private fun workbook() =
        XML +
            "<workbook xmlns=\"$NS\" xmlns:r=\"$NS_REL\"><sheets>" +
            "<sheet name=\"${escapar(NOME_ABA)}\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>"

    /** Estilos: 0 padrão, 1 data `dd/mm/yyyy`, 2 número `#,##0.00` (formato embutido 4), 3 cabeçalho em negrito. */
    private const val ESTILOS =
        XML +
            "<styleSheet xmlns=\"$NS\">" +
            "<numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"dd/mm/yyyy\"/></numFmts>" +
            "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font>" +
            "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>" +
            "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill>" +
            "<fill><patternFill patternType=\"gray125\"/></fill></fills>" +
            "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>" +
            "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
            "<cellXfs count=\"4\">" +
            "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
            "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
            "<xf numFmtId=\"4\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
            "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>" +
            "</cellXfs>" +
            "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>" +
            "</styleSheet>"
}
