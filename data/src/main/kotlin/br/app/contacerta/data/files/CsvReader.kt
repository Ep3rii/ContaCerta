package br.app.contacerta.data.files

import br.app.contacerta.domain.importacao.AbaPlanilha
import br.app.contacerta.domain.importacao.Celula
import java.io.BufferedReader
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/**
 * Leitor de .csv (research R4): uma aba com o nome do arquivo; separador `;`, `,` ou tab detectado na primeira
 * linha; aspas RFC 4180 (inclusive quebras de linha dentro de aspas); UTF-8 com ou sem BOM e, se o arquivo não
 * for UTF-8 válido, Windows-1252. Lê em streaming.
 */
object CsvReader {
    private val WINDOWS_1252: Charset = Charset.forName("windows-1252")
    private const val BOM = '\uFEFF'
    private const val TAMANHO_BLOCO = 64 * 1024
    private const val NL = '\n'.code
    private val FINS_DE_LINHA = setOf(NL, CR)
    private const val CR = '\r'.code

    /** Abre o [arquivo] como uma aba chamada [nomeAba]. */
    fun abrir(
        arquivo: File,
        nomeAba: String,
    ): ArquivoPlanilha {
        val charset = if (ehUtf8(arquivo)) Charsets.UTF_8 else WINDOWS_1252
        val separador = arquivo.inputStream().use { detectarSeparador(leitor(it, charset)) }
        return ArquivoCsv(arquivo, nomeAba, charset, separador)
    }

    /** `true` se todo o arquivo decodifica como UTF-8 sem erros. */
    internal fun ehUtf8(arquivo: File): Boolean {
        val decodificador =
            Charsets.UTF_8
                .newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            InputStreamReader(arquivo.inputStream(), decodificador).use(::lerAteOFim)
            true
        } catch (_: CharacterCodingException) {
            false
        }
    }

    private fun lerAteOFim(leitor: InputStreamReader) {
        val buffer = CharArray(TAMANHO_BLOCO)
        while (leitor.read(buffer) >= 0) Unit
    }

    private fun leitor(
        entrada: InputStream,
        charset: Charset,
    ): BufferedReader {
        val r = BufferedReader(InputStreamReader(entrada, charset), TAMANHO_BLOCO)
        r.mark(1)
        if (r.read() != BOM.code) r.reset()
        return r
    }

    /** O separador mais frequente fora de aspas na primeira linha; em empate, `;` > `,` > tab. */
    internal fun detectarSeparador(r: BufferedReader): Char {
        val contagem = mutableMapOf(';' to 0, ',' to 0, '\t' to 0)
        var emAspas = false
        var c = r.read()
        while (c >= 0 && (emAspas || c !in FINS_DE_LINHA)) {
            val ch = c.toChar()
            if (ch == '"') emAspas = !emAspas
            if (!emAspas && ch in contagem) contagem[ch] = contagem.getValue(ch) + 1
            c = r.read()
        }
        return contagem.entries.maxWith(compareBy<Map.Entry<Char, Int>> { it.value }.thenByDescending { ";,\t".indexOf(it.key) }).key
    }

    private class ArquivoCsv(
        private val arquivo: File,
        nomeAba: String,
        private val charset: Charset,
        private val separador: Char,
    ) : ArquivoPlanilha {
        private val abertos = mutableListOf<Closeable>()

        override val abas = listOf(AbaPlanilha(nomeAba, linhas()))

        override fun close() {
            abertos.forEach { it.close() }
            abertos.clear()
        }

        private fun linhas(): Sequence<List<Celula>> =
            sequence {
                val r = leitor(arquivo.inputStream(), charset).also { abertos += it }
                r.use { yieldAll(registros(it)) }
            }

        /** Registros RFC 4180: aspas duplas delimitam campos; "" dentro de aspas é uma aspa. */
        private fun registros(r: BufferedReader): Sequence<List<Celula>> =
            sequence {
                val leitor = LeitorRegistros(r, separador)
                while (true) {
                    val registro = leitor.proximo() ?: break
                    yield(registro)
                }
            }
    }
}

/** Lê um registro CSV por vez (RFC 4180), aceitando CRLF, LF ou CR como fim de linha. */
private class LeitorRegistros(
    private val r: BufferedReader,
    private val separador: Char,
) {
    private val campos = mutableListOf<String>()
    private val campo = StringBuilder()
    private var emAspas = false
    private var temConteudo = false
    private var fim = false

    /** Próximo registro, ou `null` no fim do arquivo. */
    fun proximo(): List<Celula>? {
        if (fim) return null
        var lido = r.read()
        while (lido >= 0) {
            if (consumir(lido.toChar())) return registro()
            lido = r.read()
        }
        fim = true
        return if (temConteudo || campos.isNotEmpty()) registro() else null
    }

    /** Trata um caractere; devolve `true` quando ele encerra o registro. */
    private fun consumir(ch: Char): Boolean {
        if (emAspas) {
            dentroDeAspas(ch)
            return false
        }
        return when (ch) {
            '"' -> {
                emAspas = true
                temConteudo = true
                false
            }
            separador -> {
                fecharCampo()
                temConteudo = true
                false
            }
            '\r' -> {
                r.mark(1)
                if (r.read() != '\n'.code) r.reset()
                true
            }
            '\n' -> true
            else -> {
                campo.append(ch)
                temConteudo = true
                false
            }
        }
    }

    private fun dentroDeAspas(ch: Char) {
        if (ch != '"') {
            campo.append(ch)
            return
        }
        r.mark(1)
        if (r.read() == '"'.code) {
            campo.append('"')
        } else {
            emAspas = false
            r.reset()
        }
    }

    private fun fecharCampo() {
        campos += campo.toString()
        campo.setLength(0)
    }

    private fun registro(): List<Celula> {
        fecharCampo()
        val linha = campos.map { if (it.isEmpty()) Celula.Vazia else Celula.Texto(it) }
        campos.clear()
        temConteudo = false
        return linha
    }
}
