package br.app.contacerta.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.theme.Movimento

/**
 * Caixa de busca do app: pílula nas cores do tema, lupa, texto de exemplo e, quando há texto, o botão de limpar. Com o
 * foco, a borda e a lupa ganham a cor de destaque.
 */
@Composable
fun CampoBusca(
    texto: String,
    onTexto: (String) -> Unit,
    modifier: Modifier = Modifier,
    rotulo: String = stringResource(R.string.buscar),
) {
    val c = MaterialTheme.colorScheme
    val interacao = remember { MutableInteractionSource() }
    val focado by interacao.collectIsFocusedAsState()
    val borda by animateColorAsState(if (focado) c.secondary else c.outlineVariant, Movimento.curto(), label = "busca_borda")
    val espessura by animateDpAsState(if (focado) 2.dp else 1.dp, Movimento.curto(), label = "busca_espessura")
    val lupa by animateColorAsState(if (focado) c.secondary else c.onSurfaceVariant, Movimento.curto(), label = "busca_lupa")
    val teclado = LocalSoftwareKeyboardController.current
    // O texto fica aqui e só é trocado quando muda de fora (ex.: "Limpar filtros"): a volta pelo ViewModel chega
    // atrasada e, ao digitar rápido, apagaria letras e moveria o cursor.
    var campo by remember { mutableStateOf(TextFieldValue(texto, TextRange(texto.length))) }
    if (campo.text != texto && !focado) campo = TextFieldValue(texto, TextRange(texto.length))
    BasicTextField(
        value = campo,
        onValueChange = {
            campo = it
            if (it.text != texto) onTexto(it.text)
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.onSurface),
        cursorBrush = SolidColor(c.secondary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { teclado?.hide() }),
        interactionSource = interacao,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = rotulo },
        decorationBox = { caixa ->
            Surface(shape = CircleShape, color = c.surfaceContainerLowest, border = BorderStroke(espessura, borda)) {
                Row(Modifier.heightIn(min = 48.dp).padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = lupa, modifier = Modifier.size(20.dp))
                    Box(Modifier.weight(1f).padding(start = 10.dp), contentAlignment = Alignment.CenterStart) {
                        if (campo.text.isEmpty()) LinhaUnica(rotulo, MaterialTheme.typography.bodyLarge.copy(color = c.onSurfaceVariant))
                        caixa()
                    }
                    AnimatedVisibility(campo.text.isNotEmpty(), enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                        BotaoIcone(Icons.Filled.Close, stringResource(R.string.limpar_busca), {
                            campo = TextFieldValue()
                            onTexto("")
                        })
                    }
                    if (campo.text.isEmpty()) Box(Modifier.width(10.dp))
                }
            }
        },
    )
}
