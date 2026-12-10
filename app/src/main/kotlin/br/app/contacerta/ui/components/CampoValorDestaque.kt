package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Valor em destaque no topo do formulário, na [cor] do tipo de lançamento. Aceita vírgula decimal (FR-005). */
@Composable
fun CampoValorDestaque(
    texto: String,
    onTextoChange: (String) -> Unit,
    rotulo: String,
    erro: String?,
    cor: Color,
    modifier: Modifier = Modifier,
) {
    val escala = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val base =
        when {
            texto.length <= 9 -> 42
            texto.length <= 13 -> 32
            else -> 24
        }
    val estilo = MaterialTheme.typography.displayMedium.copy(color = cor, fontSize = (base * minOf(escala, AMPLIACAO_VALOR) / escala).sp)
    BasicTextField(
        state = rememberTextoSincronizado(texto) { onTextoChange(filtrarValor(it)) },
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = estilo,
        outputTransformation = MilharesNoValor,
        cursorBrush = SolidColor(cor),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        modifier = modifier.fillMaxWidth().semantics { erro?.let { error(it) } },
        decorator = { campo ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    Text("R$ ", style = estilo)
                    Box(Modifier.weight(1f, fill = false).width(IntrinsicSize.Max)) {
                        if (texto.isEmpty()) Text("0,00", style = estilo, maxLines = 1)
                        campo()
                    }
                }
                erro?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
        },
    )
}

/** Ampliação máxima do valor em destaque, que já é grande por padrão. */
private const val AMPLIACAO_VALOR = 1.2f
