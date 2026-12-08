package br.app.contacerta.data.files

import br.app.contacerta.domain.importacao.AbaPlanilha
import br.app.contacerta.domain.importacao.Celula
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import org.xmlpull.v1.XmlPullParserFactory
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipFile

/** Planilha .xlsx aberta: lê textos e estilos na abertura, e as linhas sob demanda. */
internal class ArquivoXlsx(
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

    override fun close(): Unit = zip.close()

    private fun entrada(caminho: String): InputStream? = zip.getEntry(caminho.removePrefix("/"))?.let { zip.getInputStream(it) }

    private fun parser(entrada: InputStream): XmlPullParser =
        XmlPullParserFactory.newInstance().newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(entrada, null)
        }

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
        val formatosData = FORMATOS_DATA_EMBUTIDOS.toMutableSet()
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
        if (XlsxReader.formatoEhData(codigo)) formatosData += id else formatosData -= id
    }

    private fun linhas(alvo: String): Sequence<List<Celula>> =
        sequence {
            val e = entrada(alvo) ?: return@sequence
            e.use { yieldAll(LeitorLinhasXlsx(parser(it), strings, estilosData, data1904).linhas()) }
        }
}

/** Formatos numéricos embutidos do Excel que são datas (ECMA-376, 18.8.30). */
private val FORMATOS_DATA_EMBUTIDOS = (14..22).toSet() + (45..47) + (27..36) + (50..58)
