package br.app.contacerta.ui.components

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.insert

/**
 * Mostra os dígitos de um campo de dinheiro como reais (spec 015, C1): "4" aparece "0,04", "4590" aparece "45,90" e
 * "123456" aparece "1.234,56". Só insere vírgula, pontos e zeros: cada dígito digitado continua sendo um caractere
 * próprio, e apagar remove um dígito por vez. Vazio continua vazio, para o campo mostrar o "0,00" de exemplo.
 */
internal object CentavosNoValor : OutputTransformation {
    private const val CASAS = 2
    private const val GRUPO = 3

    override fun TextFieldBuffer.transformOutput() {
        val texto = asCharSequence().toString()
        val inicio = if (texto.startsWith("-")) 1 else 0
        val digitos = texto.length - inicio
        when {
            digitos <= 0 -> Unit
            digitos == 1 -> insert(inicio, "0,0")
            digitos == CASAS -> insert(inicio, "0,")
            else -> {
                // Da direita para a esquerda, para as posições já calculadas não mudarem com o que é inserido.
                insert(texto.length - CASAS, ",")
                var i = texto.length - CASAS - GRUPO
                while (i > inicio) {
                    insert(i, ".")
                    i -= GRUPO
                }
            }
        }
    }
}
