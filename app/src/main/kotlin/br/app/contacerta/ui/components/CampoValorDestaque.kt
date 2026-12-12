package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.app.contacerta.domain.format.ValorEmCentavos

/**
 * Valor em destaque no topo do formulário, na [cor] do tipo de lançamento. Digita-se a partir dos centavos, como nos
 * apps de banco (spec 015): "4590" é R$ 45,90. [texto] e [onTextoChange] usam o texto em reais ("45,90").
 */
@Composable
fun CampoValorDestaque(
    texto: String,
    onTextoChange: (String) -> Unit,
    rotulo: String,
    erro: String?,
    cor: Color,
    modifier: Modifier = Modifier,
    focarAoAbrir: Boolean = false,
) {
    // Lançamento novo: o valor já recebe o foco e o teclado abre, sem um toque a mais (spec 015).
    val foco = remember { FocusRequester() }
    var focou by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(focarAoAbrir) {
        if (focarAoAbrir && !focou) {
            foco.requestFocus()
            focou = true
        }
    }
    val escala = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val digitos = ValorEmCentavos.digitos(texto)
    val base =
        when {
            digitos.length <= 7 -> 42
            digitos.length <= 10 -> 32
            else -> 24
        }
    val estilo = MaterialTheme.typography.displayMedium.copy(color = cor, fontSize = (base * minOf(escala, AMPLIACAO_VALOR) / escala).sp)
    BasicTextField(
        state = rememberTextoSincronizado(digitos) { onTextoChange(ValorEmCentavos.texto(it)) },
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = estilo,
        inputTransformation = DigitosDoValor(),
        outputTransformation = CentavosNoValor,
        cursorBrush = SolidColor(cor),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
        modifier = modifier.fillMaxWidth().focusRequester(foco).semantics { erro?.let { error(it) } },
        decorator = { campo ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    Text("R$ ", style = estilo)
                    // O exemplo "0,00" vem antes do campo vazio, para o cursor piscar depois dele (spec 018, A2); a largura
                    // mínima deixa o cursor visível com o campo ainda vazio.
                    if (digitos.isEmpty()) Text("0,00", style = estilo, maxLines = 1)
                    Box(Modifier.weight(1f, fill = false).width(IntrinsicSize.Max).widthIn(min = LARGURA_DO_CURSOR)) { campo() }
                }
                erro?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
        },
    )
}

/** Ampliação máxima do valor em destaque, que já é grande por padrão. */
private const val AMPLIACAO_VALOR = 1.2f

/** Largura mínima do campo vazio, para o cursor aparecer. */
private val LARGURA_DO_CURSOR = 4.dp
