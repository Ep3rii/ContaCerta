package br.app.contacerta.ui.components

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.placeCursorAtEnd
import br.app.contacerta.domain.format.ValorEmCentavos

/**
 * Entrada de um campo de dinheiro (spec 015, C1): só dígitos (e o "-" no início, com [permiteNegativo]), sem zeros à
 * esquerda, e o cursor sempre no fim, porque cada dígito novo empurra os anteriores para a esquerda.
 */
internal class DigitosDoValor(
    private val permiteNegativo: Boolean = false,
) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val atual = asCharSequence().toString()
        val limpo = ValorEmCentavos.limpar(atual, permiteNegativo)
        if (limpo != atual) replace(0, length, limpo)
        placeCursorAtEnd()
    }
}
