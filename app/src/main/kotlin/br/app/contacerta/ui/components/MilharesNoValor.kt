package br.app.contacerta.ui.components

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.insert

/**
 * Mostra o valor digitado com ponto de milhar ("15000,5" aparece como "15.000,5"), sem mudar o que foi digitado: os
 * pontos só existem na tela, e o cursor anda por cima deles.
 */
internal object MilharesNoValor : OutputTransformation {
    private const val GRUPO = 3

    override fun TextFieldBuffer.transformOutput() {
        val texto = asCharSequence().toString()
        val fimInteiro = texto.indexOf(',').let { if (it < 0) texto.length else it }
        // Da direita para a esquerda, para as posições já calculadas não mudarem com os pontos inseridos.
        var i = fimInteiro - GRUPO
        while (i > 0) {
            insert(i, ".")
            i -= GRUPO
        }
    }
}
