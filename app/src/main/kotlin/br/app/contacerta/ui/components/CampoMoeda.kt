package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

/**
 * Campo de valor que aceita vírgula decimal (FR-005). O texto é interpretado por `MoedaBr` ao salvar.
 * Com [permiteNegativo], aceita um "-" no início (ex.: saldo inicial de uma conta no vermelho).
 */
@Composable
fun CampoMoeda(
    texto: String,
    onTextoChange: (String) -> Unit,
    rotulo: String,
    erro: String?,
    modifier: Modifier = Modifier,
    permiteNegativo: Boolean = false,
) {
    OutlinedTextField(
        value = texto,
        onValueChange = { novo ->
            val sinal = if (permiteNegativo && novo.trimStart().startsWith("-")) "-" else ""
            onTextoChange(sinal + filtrarValor(novo))
        },
        label = { Text(rotulo) },
        prefix = { Text("R$ ") },
        isError = erro != null,
        supportingText = erro?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}
