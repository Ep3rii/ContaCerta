package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType

/**
 * Linha com texto digitável; tocar em qualquer ponto dela dá foco ao campo. [teclado] escolhe letras ou números, e
 * [exemplo] aparece apagado enquanto o campo está vazio. [apoio] fica em letra menor logo abaixo do rótulo.
 */
@Composable
fun LinhaTexto(
    rotulo: String,
    texto: String,
    onTextoChange: (String) -> Unit,
    erro: String?,
    modifier: Modifier = Modifier,
    umaLinha: Boolean = true,
    teclado: KeyboardType = KeyboardType.Text,
    exemplo: String? = null,
    apoio: String? = null,
) {
    var focado by remember { mutableStateOf(false) }
    BasicTextField(
        state = rememberTextoSincronizado(texto, onTextoChange),
        lineLimits = if (umaLinha) TextFieldLineLimits.SingleLine else TextFieldLineLimits.Default,
        textStyle = estiloValor(),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions =
            KeyboardOptions(
                capitalization = if (teclado == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
                keyboardType = teclado,
                imeAction = if (umaLinha) ImeAction.Next else ImeAction.Default,
            ),
        modifier = modifier.fillMaxWidth().onFocusChanged { focado = it.isFocused }.semantics { erro?.let { error(it) } },
        decorator = { campo ->
            LinhaFormulario(rotulo, erro, Modifier.destaqueDeFoco(focado), apoio) { m ->
                Box(m, propagateMinConstraints = true) {
                    if (texto.isEmpty() && exemplo != null) {
                        Text(exemplo, style = estiloValor(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    campo()
                }
            }
        },
    )
}
