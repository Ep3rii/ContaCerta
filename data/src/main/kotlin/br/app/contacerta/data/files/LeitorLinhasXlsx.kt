package br.app.contacerta.data.files

import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.importacao.Celula
import org.xmlpull.v1.XmlPullParser

/** Percorre `sheetData` produzindo uma lista de células por linha, preenchendo lacunas com [Celula.Vazia]. */
internal class LeitorLinhasXlsx(
    private val p: XmlPullParser,
    private val strings: List<String>,
    private val estilosData: Set<Int>,
    private val data1904: Boolean,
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
                coluna = p.atributo("r")?.let { XlsxReader.indiceColuna(it) } ?: (coluna + 1)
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

/** Dias entre os dois sistemas de datas do Excel (1900 e 1904). */
private const val DIAS_1904 = 1462.0

/** Tamanho de `aaaa-mm-dd`. */
private const val DATA_ISO = 10
