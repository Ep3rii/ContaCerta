package br.app.contacerta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.LocalDate

/** Acima desta escala de fonte, o rótulo fica em cima do valor em vez de ao lado (FR-037). */
private const val FONTE_EMPILHAR = 1.3f

/** Ampliação máxima do valor em destaque, que já é grande por padrão. */
private const val AMPLIACAO_VALOR = 1.2f

/** Texto curto que encolhe até caber numa linha (fonte ampliada — FR-037). */
@Composable
fun LinhaUnica(
    texto: String,
    estilo: TextStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        texto,
        style = estilo,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 4.sp, maxFontSize = estilo.fontSize),
        modifier = modifier,
    )
}

/** Linha de formulário dentro de um cartão: rótulo à esquerda, conteúdo à direita e o erro embaixo. */
@Composable
private fun Linha(
    rotulo: String,
    erro: String?,
    modifier: Modifier = Modifier,
    conteudo: @Composable (Modifier) -> Unit,
) {
    Column(
        modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        val titulo = @Composable {
            Text(rotulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (LocalDensity.current.fontScale > FONTE_EMPILHAR) {
            titulo()
            conteudo(Modifier.fillMaxWidth())
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                titulo()
                conteudo(Modifier.weight(1f))
            }
        }
        erro?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun estiloValor() = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End)

/** Linha com texto digitável; tocar em qualquer ponto dela dá foco ao campo. */
@Composable
fun LinhaTexto(
    rotulo: String,
    texto: String,
    onTextoChange: (String) -> Unit,
    erro: String?,
    modifier: Modifier = Modifier,
    umaLinha: Boolean = true,
) {
    BasicTextField(
        value = texto,
        onValueChange = onTextoChange,
        singleLine = umaLinha,
        textStyle = estiloValor(),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = if (umaLinha) ImeAction.Next else ImeAction.Default,
            ),
        modifier = modifier.fillMaxWidth().semantics { erro?.let { error(it) } },
        decorationBox = { campo -> Linha(rotulo, erro) { m -> Box(m, propagateMinConstraints = true) { campo() } } },
    )
}

/** Linha que abre um menu de opções. [opcoes] são pares (id, nome); cada opção tem a tag `"$tag:$id"`. */
@Composable
fun LinhaSelecao(
    rotulo: String,
    opcoes: List<Pair<String, String>>,
    selecionado: String?,
    erro: String?,
    onSelecionar: (String) -> Unit,
    tag: String,
) {
    var aberto by remember { mutableStateOf(false) }
    Box {
        val nome = opcoes.firstOrNull { it.first == selecionado }?.second ?: stringResource(R.string.form_escolher)
        LinhaClicavel(rotulo, nome, erro, Role.DropdownList, Modifier.testTag(tag)) { aberto = true }
        Box(Modifier.align(Alignment.BottomEnd)) {
            DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
                opcoes.forEach { (id, opcao) ->
                    DropdownMenuItem(
                        text = { Text(opcao) },
                        onClick = {
                            aberto = false
                            onSelecionar(id)
                        },
                        modifier = Modifier.testTag("$tag:$id"),
                    )
                }
            }
        }
    }
}

/** Linha de data `dd/mm/aaaa` que abre o calendário. */
@Composable
fun LinhaData(
    rotulo: String,
    data: LocalDate?,
    erro: String?,
    onDataChange: (LocalDate) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    LinhaClicavel(rotulo, data?.let(DataBr::formatar) ?: stringResource(R.string.form_escolher), erro, Role.Button) { aberto = true }
    if (aberto) DialogoData(data, onDataChange) { aberto = false }
}

@Composable
private fun LinhaClicavel(
    rotulo: String,
    valor: String,
    erro: String?,
    papel: Role,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Linha(rotulo, erro, modifier.clickable(role = papel, onClick = onClick).semantics { erro?.let { error(it) } }) { m ->
        Row(m, verticalAlignment = Alignment.CenterVertically) {
            Text(valor, style = estiloValor(), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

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
        value = texto,
        onValueChange = { onTextoChange(filtrarValor(it)) },
        singleLine = true,
        textStyle = estilo,
        cursorBrush = SolidColor(cor),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        modifier = modifier.fillMaxWidth().semantics { erro?.let { error(it) } },
        decorationBox = { campo ->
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

/** Acima desta escala de fonte, valores e selos descem para a linha de baixo (FR-037). */
const val FONTE_AMPLIADA = 1.15f
