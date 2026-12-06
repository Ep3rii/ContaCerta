package br.app.contacerta.data.files

import br.app.contacerta.domain.exportacao.LinhaExportacao
import java.io.OutputStream
import java.io.OutputStreamWriter

/**
 * Escritor de CSV para o Excel pt-BR (FR-024, research R5): UTF-8 com BOM, separador `;`, quebra CRLF e aspas
 * duplas em campos com `;`, aspas ou quebra de linha (aspas internas duplicadas).
 */
object CsvWriter {
    private const val SEPARADOR = ';'
    private const val FIM_DE_LINHA = "\r\n"

    /** Grava o cabeçalho e as [linhas] em [saida]. Não fecha o stream. */
    fun escrever(
        saida: OutputStream,
        linhas: Sequence<LinhaExportacao>,
    ) {
        val w = OutputStreamWriter(saida, Charsets.UTF_8).buffered()
        w.write("\uFEFF")
        w.write(registro(LinhaExportacao.CABECALHO))
        linhas.forEach { w.write(registro(it.comoTexto())) }
        w.flush()
    }

    private fun registro(campos: List<String>): String = campos.joinToString(SEPARADOR.toString(), postfix = FIM_DE_LINHA) { campo(it) }

    /** Campo com aspas quando necessário. */
    internal fun campo(texto: String): String = if (texto.any { it in ESPECIAIS }) "\"" + texto.replace("\"", "\"\"") + "\"" else texto

    /** Caracteres que obrigam o campo a ficar entre aspas. */
    private val ESPECIAIS = setOf(SEPARADOR, '"', '\n', '\r')
}
