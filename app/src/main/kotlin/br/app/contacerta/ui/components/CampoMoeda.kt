package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import br.app.contacerta.domain.format.ValorEmCentavos

/**
 * Campo de valor com contorno, digitado a partir dos centavos (spec 015): "4590" é R$ 45,90. [texto] e [onTextoChange]
 * usam o texto em reais ("45,90"), que `MoedaBr` interpreta ao salvar.
 */
@Composable
fun CampoMoeda(
    texto: String,
    onTextoChange: (String) -> Unit,
    rotulo: String,
    erro: String?,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        state = rememberTextoSincronizado(ValorEmCentavos.digitos(texto)) { onTextoChange(ValorEmCentavos.texto(it)) },
        label = { Text(rotulo) },
        prefix = { Text("R$ ") },
        placeholder = { Text("0,00") },
        isError = erro != null,
        supportingText = erro?.let { { Text(it) } },
        inputTransformation = DigitosDoValor(),
        outputTransformation = CentavosNoValor,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
        lineLimits = TextFieldLineLimits.SingleLine,
        modifier = modifier.fillMaxWidth(),
    )
}
