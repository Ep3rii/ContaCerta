package br.app.contacerta.data.files

import java.io.File
import java.util.zip.ZipException
import java.util.zip.ZipFile

/**
 * Leitor de .xlsx em streaming (research R4, ADR 0003): `ZipFile` + `XmlPullParser`, uma linha por vez, com
 * memória constante (só as strings compartilhadas ficam na memória). Entende strings compartilhadas e
 * inline, fórmulas com resultado em texto, datas por estilo numérico e o sistema de datas 1904.
 */
object XlsxReader {
    /** Abre o .xlsx. @throws ArquivoIlegivelException se o ZIP ou o XML estiverem corrompidos. */
    fun abrir(arquivo: File): ArquivoPlanilha =
        try {
            ArquivoXlsx(ZipFile(arquivo))
        } catch (e: ZipException) {
            throw ArquivoIlegivelException("O arquivo .xlsx está corrompido.", e)
        }

    private val entreAspas = Regex(""""[^"]*"""")
    private val entreColchetes = Regex("""\[[^\]]*]""")
    private val escapes = Regex("""\\.""")

    /** `true` se o código de formato personalizado exibe data (tem d ou y fora de aspas e colchetes). */
    internal fun formatoEhData(codigo: String): Boolean {
        val limpo = codigo.replace(entreAspas, "").replace(entreColchetes, "").replace(escapes, "").lowercase()
        return limpo.contains('d') || limpo.contains('y')
    }

    /** Índice da coluna a partir da referência da célula ("C12" → 2), ou `null` se não houver letras. */
    internal fun indiceColuna(referencia: String): Int? {
        var indice = 0
        var letras = 0
        for (ch in referencia) {
            if (ch !in 'A'..'Z' && ch !in 'a'..'z') break
            indice = indice * ALFABETO + (ch.uppercaseChar() - 'A' + 1)
            letras++
        }
        return if (letras == 0) null else indice - 1
    }

    private const val ALFABETO = 26
}
