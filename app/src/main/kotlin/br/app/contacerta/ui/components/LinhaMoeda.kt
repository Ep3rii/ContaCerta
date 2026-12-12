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
import androidx.compose.ui.text.input.KeyboardType
import br.app.contacerta.domain.format.ValorEmCentavos

/**
 * Linha de formulário para dinheiro, digitado a partir dos centavos (spec 015): "4590" é R$ 45,90. Com
 * [permiteNegativo], um "-" no início deixa o valor negativo (saldo inicial no vermelho).
 */
@Composable
fun LinhaMoeda(
    rotulo: String,
    texto: String,
    onTextoChange: (String) -> Unit,
    erro: String?,
    modifier: Modifier = Modifier,
    permiteNegativo: Boolean = false,
) {
    val digitos = ValorEmCentavos.digitos(texto)
    var focado by remember { mutableStateOf(false) }
    BasicTextField(
        state = rememberTextoSincronizado(digitos) { onTextoChange(ValorEmCentavos.texto(it)) },
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = estiloValor(),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        inputTransformation = DigitosDoValor(permiteNegativo),
        outputTransformation = CentavosNoValor,
        // O teclado de senha numérica tem só números; quem aceita negativo precisa do "-" do teclado de números.
        keyboardOptions =
            KeyboardOptions(
                keyboardType = if (permiteNegativo) KeyboardType.Number else KeyboardType.NumberPassword,
                imeAction = ImeAction.Next,
            ),
        modifier = modifier.fillMaxWidth().onFocusChanged { focado = it.isFocused }.semantics { erro?.let { error(it) } },
        decorator = { campo ->
            LinhaFormulario(rotulo, erro, Modifier.destaqueDeFoco(focado)) { m ->
                Box(m, propagateMinConstraints = true) {
                    if (digitos.isEmpty()) Text("0,00", style = estiloValor(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    campo()
                }
            }
        },
    )
}
