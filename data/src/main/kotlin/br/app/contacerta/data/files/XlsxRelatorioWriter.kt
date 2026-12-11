package br.app.contacerta.data.files

import br.app.contacerta.domain.relatorio.CelulaRelatorio
import br.app.contacerta.domain.relatorio.DocumentoRelatorio
import br.app.contacerta.domain.relatorio.SecaoRelatorio
import java.io.OutputStream
import java.io.Writer
import java.math.BigDecimal
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Relatório completo em `.xlsx` (spec 014, US4): uma aba por seção, com o título do relatório na primeira linha da
 * aba "Resumo". Usa os mesmos estilos da planilha de lançamentos ([XlsxWriter]).
 */
object XlsxRelatorioWriter {
    private const val ESTILO_DATA = 1
    private const val ESTILO_VALOR = 2
    private const val ESTILO_CABECALHO = 3
    private const val TAMANHO_NOME_ABA = 31
    private val proibidosNoNome = Regex("[\\[\\]:*?/\\\\]")

    /** Grava o [documento] em [saida]. Não fecha o stream. */
    fun escrever(
        saida: OutputStream,
        documento: DocumentoRelatorio,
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
        val secoes = documento.secoes
        parte("[Content_Types].xml") { w.write(tipos(secoes.size)) }
        parte("_rels/.rels") { w.write(RELS) }
        parte("xl/workbook.xml") { w.write(workbook(secoes)) }
        parte("xl/_rels/workbook.xml.rels") { w.write(relsWorkbook(secoes.size)) }
        parte("xl/styles.xml") { w.write(XlsxWriter.ESTILOS) }
        secoes.forEachIndexed { i, s ->
            val titulo = if (i == 0) listOf(documento.titulo, documento.subtitulo) else emptyList()
            parte("xl/worksheets/sheet${i + 1}.xml") { aba(w, s, titulo) }
        }
        zip.finish()
    }

    /** Nome válido de aba: até 31 caracteres e sem `[ ] : * ? / \`. */
    internal fun nomeDaAba(titulo: String): String = titulo.replace(proibidosNoNome, " ").take(TAMANHO_NOME_ABA).trim()

    private fun aba(
        w: Writer,
        secao: SecaoRelatorio,
        titulo: List<String>,
    ) {
        w.write(XlsxWriter.XML)
        w.write(
            "<worksheet xmlns=\"${XlsxWriter.NS}\">" +
                "<cols><col min=\"1\" max=\"${secao.colunas.size}\" width=\"22\" customWidth=\"1\"/></cols>",
        )
        w.write("<sheetData>")
        var numero = 1
        titulo.forEach { t ->
            w.write("<row r=\"$numero\">")
            texto(w, XlsxWriter.ref(0, numero), t, ESTILO_CABECALHO)
            w.write("</row>")
            numero++
        }
        if (titulo.isNotEmpty()) numero++
        w.write("<row r=\"$numero\">")
        secao.colunas.forEachIndexed { i, nome -> texto(w, XlsxWriter.ref(i, numero), nome, ESTILO_CABECALHO) }
        w.write("</row>")
        secao.linhas.forEach { linha ->
            numero++
            w.write("<row r=\"$numero\">")
            linha.forEachIndexed { i, c -> celula(w, XlsxWriter.ref(i, numero), c) }
            w.write("</row>")
        }
        w.write("</sheetData></worksheet>")
    }

    private fun celula(
        w: Writer,
        ref: String,
        c: CelulaRelatorio,
    ) {
        when (c) {
            is CelulaRelatorio.Texto -> texto(w, ref, c.texto)
            is CelulaRelatorio.Data -> w.write("<c r=\"$ref\" s=\"$ESTILO_DATA\"><v>${XlsxWriter.serial(c.data)}</v></c>")
            is CelulaRelatorio.Valor ->
                w.write("<c r=\"$ref\" s=\"$ESTILO_VALOR\"><v>${BigDecimal.valueOf(c.valor.cents, 2).toPlainString()}</v></c>")
        }
    }

    private fun texto(
        w: Writer,
        ref: String,
        valor: String,
        estilo: Int = 0,
    ) {
        if (valor.isEmpty()) return
        val s = if (estilo != 0) " s=\"$estilo\"" else ""
        w.write("<c r=\"$ref\" t=\"inlineStr\"$s><is><t xml:space=\"preserve\">${XlsxWriter.escapar(valor)}</t></is></c>")
    }

    private fun tipos(abas: Int): String =
        XlsxWriter.XML +
            "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/xl/workbook.xml\" " +
            "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
            (1..abas).joinToString("") {
                "<Override PartName=\"/xl/worksheets/sheet$it.xml\" " +
                    "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            } +
            "<Override PartName=\"/xl/styles.xml\" " +
            "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
            "</Types>"

    private val RELS =
        XlsxWriter.XML +
            "<Relationships xmlns=\"${XlsxWriter.NS_PKG}\"><Relationship Id=\"rId1\" " +
            "Type=\"${XlsxWriter.NS_REL}/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>"

    private fun relsWorkbook(abas: Int): String =
        XlsxWriter.XML +
            "<Relationships xmlns=\"${XlsxWriter.NS_PKG}\">" +
            (1..abas).joinToString("") {
                "<Relationship Id=\"rId$it\" Type=\"${XlsxWriter.NS_REL}/worksheet\" Target=\"worksheets/sheet$it.xml\"/>"
            } +
            "<Relationship Id=\"rId${abas + 1}\" Type=\"${XlsxWriter.NS_REL}/styles\" Target=\"styles.xml\"/></Relationships>"

    private fun workbook(secoes: List<SecaoRelatorio>): String =
        XlsxWriter.XML +
            "<workbook xmlns=\"${XlsxWriter.NS}\" xmlns:r=\"${XlsxWriter.NS_REL}\"><sheets>" +
            secoes
                .mapIndexed {
                    i,
                    s,
                    ->
                    "<sheet name=\"${XlsxWriter.escapar(nomeDaAba(s.titulo))}\" sheetId=\"${i + 1}\" r:id=\"rId${i + 1}\"/>"
                }
                .joinToString("") +
            "</sheets></workbook>"
}
