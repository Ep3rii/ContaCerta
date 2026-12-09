package br.app.contacerta.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** Mostra o valor digitado com ponto de milhar ("15000,5" aparece como "15.000,5"), sem mudar o que foi digitado. */
internal object MilharesNoValor : VisualTransformation {
    private const val GRUPO = 3

    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val fimInteiro = original.indexOf(',').let { if (it < 0) original.length else it }
        val inteiro = original.substring(0, fimInteiro)
        // Quantos pontos entram antes de cada posição da parte inteira.
        val pontosAntes = IntArray(original.length + 1)
        val saida = StringBuilder()
        inteiro.forEachIndexed { i, c ->
            if (i > 0 && (inteiro.length - i) % GRUPO == 0) saida.append('.')
            pontosAntes[i] = saida.length - i
            saida.append(c)
        }
        val total = saida.length - inteiro.length
        for (i in inteiro.length..original.length) pontosAntes[i] = total
        saida.append(original.substring(fimInteiro))
        val mapa =
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = offset + pontosAntes[offset.coerceIn(0, original.length)]

                override fun transformedToOriginal(offset: Int): Int =
                    (0..original.length).lastOrNull { it + pontosAntes[it] <= offset } ?: 0
            }
        return TransformedText(AnnotatedString(saida.toString()), mapa)
    }
}
