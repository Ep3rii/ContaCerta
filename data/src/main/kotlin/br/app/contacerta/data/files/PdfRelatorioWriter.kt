package br.app.contacerta.data.files

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.format.MoedaBr
import br.app.contacerta.domain.relatorio.CelulaRelatorio
import br.app.contacerta.domain.relatorio.DocumentoRelatorio
import br.app.contacerta.domain.relatorio.SecaoRelatorio
import java.io.OutputStream

/**
 * Relatório completo em PDF A4 (spec 014, US4), com o `PdfDocument` do próprio Android: título, data de geração e uma
 * tabela por seção, que continua na página seguinte com o cabeçalho repetido. Cada página tem o número no rodapé.
 */
class PdfRelatorioWriter private constructor(
    private val pdf: PdfDocument,
) {
    private var pagina: PdfDocument.Page? = null
    private var numero = 0
    private var y = 0f

    private val canvas: Canvas get() = requireNotNull(pagina) { "Página do PDF não aberta antes de desenhar" }.canvas

    private fun novaPagina() {
        pagina?.let { fecharPagina(it) }
        numero++
        pagina = pdf.startPage(PdfDocument.PageInfo.Builder(LARGURA, ALTURA, numero).create())
        y = MARGEM
    }

    private fun fecharPagina(p: PdfDocument.Page) {
        p.canvas.drawText("Página $numero", LARGURA - MARGEM, ALTURA - MARGEM / 2, rodape)
        pdf.finishPage(p)
    }

    /** Começa outra página se faltar espaço para [altura] pontos. */
    private fun garantir(altura: Float): Boolean {
        if (y + altura <= ALTURA - MARGEM) return false
        novaPagina()
        return true
    }

    private fun desenharSecao(secao: SecaoRelatorio) {
        garantir(ALTURA_TITULO_SECAO + ALTURA_LINHA * 2)
        y += ESPACO_ANTES_SECAO
        canvas.drawText(secao.titulo, MARGEM, y, tituloSecao)
        y += ALTURA_LINHA
        val larguras = larguras(secao)
        cabecalho(secao, larguras)
        if (secao.linhas.isEmpty()) {
            canvas.drawText("Nada no período", MARGEM, y, suave)
            y += ALTURA_LINHA
        }
        secao.linhas.forEach { linha ->
            if (garantir(ALTURA_LINHA)) cabecalho(secao, larguras)
            var x = MARGEM
            linha.forEachIndexed { i, c ->
                val largura = larguras[i]
                val texto = ajustar(texto(c), largura - FOLGA, corpo)
                if (c is CelulaRelatorio.Valor) {
                    canvas.drawText(texto, x + largura - FOLGA, y, corpoDireita)
                } else {
                    canvas.drawText(texto, x, y, corpo)
                }
                x += largura
            }
            y += ALTURA_LINHA
        }
    }

    private fun cabecalho(
        secao: SecaoRelatorio,
        larguras: List<Float>,
    ) {
        var x = MARGEM
        secao.colunas.forEachIndexed { i, nome ->
            val texto = ajustar(nome, larguras[i] - FOLGA, negrito)
            // O título acompanha o alinhamento da coluna: valores ficam à direita.
            if (secao.linhas.any { it.getOrNull(i) is CelulaRelatorio.Valor }) {
                canvas.drawText(texto, x + larguras[i] - FOLGA, y, negritoDireita)
            } else {
                canvas.drawText(texto, x, y, negrito)
            }
            x += larguras[i]
        }
        canvas.drawLine(MARGEM, y + LINHA_SOB_CABECALHO, LARGURA - MARGEM, y + LINHA_SOB_CABECALHO, divisoria)
        y += ALTURA_LINHA
    }

    /** Colunas de texto livre (descrição, nomes) ganham mais espaço que as de data e valor, que precisam caber inteiras. */
    private fun larguras(secao: SecaoRelatorio): List<Float> {
        val pesos =
            secao.colunas.indices.map { i ->
                if (secao.linhas.any { it.getOrNull(i) is CelulaRelatorio.Texto }) PESO_TEXTO else PESO_VALOR
            }
        val util = LARGURA - 2 * MARGEM
        return pesos.map { it / pesos.sum() * util }
    }

    private fun texto(c: CelulaRelatorio): String =
        when (c) {
            is CelulaRelatorio.Texto -> c.texto
            is CelulaRelatorio.Valor -> MoedaBr.formatar(c.valor)
            is CelulaRelatorio.Data -> DataBr.formatar(c.data)
        }

    private fun ajustar(
        texto: String,
        largura: Float,
        tinta: Paint,
    ): String {
        if (tinta.measureText(texto) <= largura) return texto
        val cabe = tinta.breakText(texto, true, largura - tinta.measureText("…"), null)
        return texto.take(cabe) + "…"
    }

    companion object {
        /** A4 em pontos (1/72 de polegada). */
        private const val LARGURA = 595
        private const val ALTURA = 842
        private const val MARGEM = 36f
        private const val ALTURA_LINHA = 14f
        private const val ALTURA_TITULO_SECAO = 24f
        private const val ESPACO_ANTES_SECAO = 12f
        private const val LINHA_SOB_CABECALHO = 4f
        private const val FOLGA = 6f
        private const val PESO_TEXTO = 2f
        private const val PESO_VALOR = 1.4f
        private const val CORPO = 8.5f
        private const val TITULO = 16f
        private const val SUBTITULO = 9f
        private const val TITULO_SECAO = 11.5f
        private val MARINHO = Color.rgb(0x0B, 0x25, 0x45)
        private val CINZA = Color.rgb(0x55, 0x60, 0x70)

        private fun tinta(
            tamanho: Float,
            cor: Int = Color.BLACK,
            estilo: Int = Typeface.NORMAL,
            alinhamento: Paint.Align = Paint.Align.LEFT,
        ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = tamanho
            color = cor
            typeface = Typeface.create(Typeface.SANS_SERIF, estilo)
            textAlign = alinhamento
        }

        private val titulo = tinta(TITULO, MARINHO, Typeface.BOLD)
        private val subtitulo = tinta(SUBTITULO, CINZA)
        private val tituloSecao = tinta(TITULO_SECAO, MARINHO, Typeface.BOLD)
        private val negrito = tinta(CORPO, estilo = Typeface.BOLD)
        private val negritoDireita = tinta(CORPO, estilo = Typeface.BOLD, alinhamento = Paint.Align.RIGHT)
        private val corpo = tinta(CORPO)
        private val corpoDireita = tinta(CORPO, alinhamento = Paint.Align.RIGHT)
        private val suave = tinta(CORPO, CINZA)
        private val rodape = tinta(SUBTITULO, CINZA, alinhamento = Paint.Align.RIGHT)
        private val divisoria = Paint().apply { color = CINZA }

        /** Grava o [documento] em [saida] e devolve o número de páginas. Não fecha o stream. */
        fun escrever(
            saida: OutputStream,
            documento: DocumentoRelatorio,
        ): Int {
            val pdf = PdfDocument()
            try {
                val w = PdfRelatorioWriter(pdf)
                w.novaPagina()
                w.y += TITULO
                w.canvas.drawText(documento.titulo, MARGEM, w.y, titulo)
                w.y += ALTURA_LINHA
                w.canvas.drawText(documento.subtitulo, MARGEM, w.y, subtitulo)
                w.y += ALTURA_LINHA
                documento.secoes.forEach { w.desenharSecao(it) }
                w.pagina?.let { w.fecharPagina(it) }
                pdf.writeTo(saida)
                return w.numero
            } finally {
                pdf.close()
            }
        }
    }
}
