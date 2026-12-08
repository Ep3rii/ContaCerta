package br.app.contacerta.data.files

import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.importacao.AbaPlanilha
import br.app.contacerta.domain.importacao.Celula
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.IOException
import java.io.InputStream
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

    /** Formatos numéricos embutidos do Excel que são datas (ECMA-376, 18.8.30). */
    private val formatosDataEmbutidos = (14..22).toSet() + (45..47) + (27..36) + (50..58)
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
    private const val DIAS_1904 = 1462.0

    private class ArquivoXlsx(
        private val zip: ZipFile,
    ) : ArquivoPlanilha {
        private val data1904: Boolean
        private val estilosData: Set<Int>
        private val strings: List<String>
        override val abas: List<AbaPlanilha>

        init {
            try {
                val (nomes, alvos, em1904) = lerWorkbook()
                data1904 = em1904
                strings = lerStrings()
                estilosData = lerEstilosData()
                abas = nomes.zip(alvos).map { (nome, alvo) -> AbaPlanilha(nome, linhas(alvo)) }
            } catch (e: XmlPullParserException) {
                zip.close()
                throw ArquivoIlegivelException("O conteúdo do arquivo .xlsx está corrompido.", e)
            } catch (e: IOException) {
                zip.close()
                throw ArquivoIlegivelException("Não foi possível ler o arquivo .xlsx.", e)
            }
        }

        override fun close() = zip.close()

        private fun entrada(caminho: String): InputStream? = zip.getEntry(caminho.removePrefix("/"))?.let { zip.getInputStream(it) }

        private fun parser(entrada: InputStream): XmlPullParser =
            XmlPullParserFactory.newInstance().newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                setInput(entrada, null)
            }

        /** Nome local da tag (sem prefixo de namespace, ex.: "x:row" → "row"). */
        private val XmlPullParser.local: String get() = name.substringAfter(':')

        private fun XmlPullParser.atributo(nome: String): String? =
            (0 until attributeCount).firstOrNull { getAttributeName(it).substringAfter(':') == nome }?.let { getAttributeValue(it) }

        /** Percorre o XML de [caminho] (se existir), chamando os tratadores a cada tag aberta, texto e tag fechada. */
        private fun percorrer(
            caminho: String,
            aoAbrir: (XmlPullParser) -> Unit = {},
            aoLerTexto: (String) -> Unit = {},
            aoFechar: (String) -> Unit = {},
        ): Boolean {
            val e = entrada(caminho) ?: return false
            val aoReceber: (XmlPullParser) -> Unit = { p ->
                when (p.eventType) {
                    XmlPullParser.START_TAG -> aoAbrir(p)
                    XmlPullParser.TEXT -> aoLerTexto(p.text)
                    XmlPullParser.END_TAG -> aoFechar(p.local)
                }
            }
            e.use { eventos(parser(it)).forEach(aoReceber) }
            return true
        }

        /** O próprio [parser] a cada evento, até o fim do documento. */
        private fun eventos(parser: XmlPullParser): Sequence<XmlPullParser> =
            generateSequence { parser.takeIf { it.next() != XmlPullParser.END_DOCUMENT } }

        private fun lerWorkbook(): Triple<List<String>, List<String>, Boolean> {
            val rels = mutableMapOf<String, String>()
            percorrer("xl/_rels/workbook.xml.rels", aoAbrir = { p ->
                val id = p.atributo("Id")
                val alvo = p.atributo("Target")
                if (p.local == "Relationship" && id != null && alvo != null) {
                    rels[id] = if (alvo.startsWith("/")) alvo.removePrefix("/") else "xl/$alvo"
                }
            })
            val nomes = mutableListOf<String>()
            val alvos = mutableListOf<String>()
            var em1904 = false
            val achou =
                percorrer("xl/workbook.xml", aoAbrir = { p ->
                    when (p.local) {
                        "workbookPr" -> em1904 = p.atributo("date1904").let { it == "1" || it == "true" }
                        "sheet" ->
                            p.atributo("id")?.let { rels[it] }?.let { alvo ->
                                nomes += p.atributo("name").orEmpty()
                                alvos += alvo
                            }
                    }
                })
            if (!achou) throw ArquivoIlegivelException("O arquivo .xlsx não tem planilhas.")
            return Triple(nomes, alvos, em1904)
        }

        private fun lerStrings(): List<String> {
            val lista = ArrayList<String>()
            val atual = StringBuilder()
            var foneticos = 0
            var emTexto = false
            percorrer(
                "xl/sharedStrings.xml",
                aoAbrir = { p ->
                    when (p.local) {
                        "si" -> atual.setLength(0)
                        "rPh" -> foneticos++
                        "t" -> emTexto = foneticos == 0
                    }
                },
                aoLerTexto = { if (emTexto) atual.append(it) },
                aoFechar = { tag ->
                    when (tag) {
                        "t" -> emTexto = false
                        "rPh" -> foneticos--
                        "si" -> lista += atual.toString()
                    }
                },
            )
            return lista
        }

        private fun lerEstilosData(): Set<Int> {
            val formatosData = formatosDataEmbutidos.toMutableSet()
            val estilos = mutableListOf<Int>()
            var emCellXfs = false
            percorrer(
                "xl/styles.xml",
                aoAbrir = { p ->
                    when (p.local) {
                        "numFmt" ->
                            registrarFormato(
                                formatosData,
                                p.atributo("numFmtId")?.toIntOrNull(),
                                p.atributo("formatCode").orEmpty(),
                            )
                        "cellXfs" -> emCellXfs = true
                        "xf" -> if (emCellXfs) estilos += p.atributo("numFmtId")?.toIntOrNull() ?: 0
                    }
                },
                aoFechar = { if (it == "cellXfs") emCellXfs = false },
            )
            return estilos.indices.filter { estilos[it] in formatosData }.toSet()
        }

        private fun registrarFormato(
            formatosData: MutableSet<Int>,
            id: Int?,
            codigo: String,
        ) {
            if (id == null) return
            if (formatoEhData(codigo)) formatosData += id else formatosData -= id
        }

        private fun linhas(alvo: String): Sequence<List<Celula>> =
            sequence {
                val e = entrada(alvo) ?: return@sequence
                e.use { yieldAll(LeitorLinhas(parser(it)).linhas()) }
            }

        /** Percorre `sheetData` produzindo uma lista de células por linha, preenchendo lacunas com [Celula.Vazia]. */
        private inner class LeitorLinhas(
            private val p: XmlPullParser,
        ) {
            private var proximaLinha = 1
            private val celulas = sortedMapOf<Int, Celula>()
            private var coluna = -1
            private var tipo: String? = null
            private var estilo = 0
            private val valor = StringBuilder()
            private var temValor = false
            private var emTexto = false
            private var emInline = false

            fun linhas(): Sequence<List<Celula>> =
                sequence {
                    while (p.next() != XmlPullParser.END_DOCUMENT) {
                        when (p.eventType) {
                            XmlPullParser.START_TAG -> inicio()?.let { yield(it) }
                            XmlPullParser.TEXT -> if (emTexto) valor.append(p.text)
                            XmlPullParser.END_TAG -> fim()?.let { yield(it) }
                        }
                    }
                }

            /** Ao abrir uma linha que não é a primeira esperada, devolve uma linha vazia (cabeçalho fora da linha 1). */
            private fun inicio(): List<Celula>? {
                when (p.local) {
                    "row" -> {
                        celulas.clear()
                        coluna = -1
                        val numero = p.atributo("r")?.toIntOrNull() ?: proximaLinha
                        val lacuna = proximaLinha == 1 && numero > 1
                        proximaLinha = numero + 1
                        if (lacuna) return emptyList()
                    }
                    "c" -> {
                        coluna = p.atributo("r")?.let { indiceColuna(it) } ?: (coluna + 1)
                        tipo = p.atributo("t")
                        estilo = p.atributo("s")?.toIntOrNull() ?: 0
                        valor.setLength(0)
                        temValor = false
                    }
                    "v" -> {
                        emTexto = true
                        temValor = true
                    }
                    "is" -> emInline = true
                    "t" ->
                        if (emInline) {
                            emTexto = true
                            temValor = true
                        }
                }
                return null
            }

            private fun fim(): List<Celula>? {
                when (p.local) {
                    "v", "t" -> emTexto = false
                    "is" -> emInline = false
                    "c" -> if (temValor && coluna >= 0) celulas[coluna] = celula()
                    "row" -> {
                        val tamanho = (celulas.keys.maxOrNull() ?: -1) + 1
                        return List(tamanho) { celulas[it] ?: Celula.Vazia }
                    }
                }
                return null
            }

            private fun celula(): Celula {
                val texto = valor.toString()
                return when (tipo) {
                    "s" -> texto.trim().toIntOrNull()?.let { strings.getOrNull(it) }?.let { Celula.Texto(it) } ?: Celula.Vazia
                    "inlineStr", "str" -> Celula.Texto(texto)
                    "b" -> Celula.Texto(if (texto.trim() == "1") "VERDADEIRO" else "FALSO")
                    "e" -> Celula.Vazia
                    "d" -> DataBr.interpretar(texto.take(DATA_ISO))?.let { Celula.Data(it) } ?: Celula.Texto(texto)
                    else -> numero(texto)
                }
            }

            private fun numero(texto: String): Celula {
                val n = texto.trim().toDoubleOrNull() ?: return if (texto.isBlank()) Celula.Vazia else Celula.Texto(texto)
                if (estilo !in estilosData) return Celula.Numero(n)
                val data = DataBr.deSerialExcel(if (data1904) n + DIAS_1904 else n) ?: return Celula.Numero(n)
                return Celula.Data(data)
            }
        }
    }

    private const val DATA_ISO = 10
}
