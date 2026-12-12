package br.app.contacerta.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.app.contacerta.ui.theme.Movimento

private val TRILHO = 4.dp
private val ALTURA = 40.dp
private const val MAX_PARA_ENCOLHER = 4

/**
 * Faixa segmentada para escolher uma entre poucas [opcoes] (valor, rótulo): o indicador desliza até a escolhida. Se
 * os rótulos couberem, a faixa ocupa a largura toda (com partes iguais quando dá); em telas estreitas, aperta as margens
 * e a fonte; se ainda assim não couber (fonte ampliada), até quatro opções dividem a faixa com o texto encolhido e,
 * com mais, a faixa rola até a escolhida.
 */
@Composable
fun <T> FaixaSegmentada(
    opcoes: List<Pair<T, String>>,
    selecionada: T,
    onSelecionar: (T) -> Unit,
    tag: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    val tipografia = MaterialTheme.typography
    val medidor = rememberTextMeasurer()
    val densidade = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val disponivel = maxWidth - TRILHO * 2 - 2.dp
        // Tenta o rótulo normal, depois com menos margem e por fim menor; se nada couber, a faixa rola.
        val tentativas = listOf(tipografia.labelLarge to 12.dp, tipografia.labelLarge to 7.dp, tipografia.labelMedium to 6.dp)
        val medidas =
            tentativas.map { (estilo, margem) ->
                estilo to
                    opcoes.map { (_, rotulo) -> with(densidade) { medidor.measure(rotulo, estilo).size.width.toDp() } + margem * 2 + 1.dp }
            }
        val (estilo, proprias) = medidas.firstOrNull { (_, l) -> l.fold(0.dp) { a, b -> a + b } <= disponivel } ?: medidas.first()
        val soma = proprias.fold(0.dp) { a, b -> a + b }
        val maior = proprias.max()
        val larguras =
            when {
                // Cabem todas com a mesma largura: faixa segmentada clássica.
                maior * opcoes.size <= disponivel -> proprias.map { disponivel / opcoes.size }
                soma <= disponivel -> proprias.map { it + (disponivel - soma) / opcoes.size }
                // Poucas opções: partes iguais e o texto encolhe, em vez de esconder uma delas atrás da rolagem.
                opcoes.size <= MAX_PARA_ENCOLHER -> proprias.map { disponivel / opcoes.size }
                else -> proprias
            }
        val rola = larguras === proprias && soma > disponivel
        val inicios = larguras.runningFold(0.dp) { a, b -> a + b }
        val i = opcoes.indexOfFirst { it.first == selecionada }.coerceAtLeast(0)
        val x by animateDpAsState(inicios[i], Movimento.medio(), label = "faixa_x")
        val largura by animateDpAsState(larguras[i], Movimento.medio(), label = "faixa_largura")
        val rolagem = rememberScrollState()
        LaunchedEffect(i, rolagem.maxValue) {
            if (rolagem.maxValue > 0) rolagem.animateScrollTo(with(densidade) { (inicios[i] - ALTURA).roundToPx() }.coerceAtLeast(0))
        }
        Surface(shape = CircleShape, color = c.surfaceContainer, border = BorderStroke(1.dp, c.outlineVariant)) {
            Box(Modifier.bordasQueSomem(rolagem).horizontalScroll(rolagem).padding(TRILHO)) {
                Box(Modifier.offset(x = x).width(largura).height(ALTURA).background(c.secondary, CircleShape))
                Row(Modifier.selectableGroup()) {
                    opcoes.forEachIndexed { k, (valor, rotulo) ->
                        Segmento(rotulo, estilo, rola, k == i, larguras[k], { onSelecionar(valor) }, Modifier.testTag(tag(valor)))
                    }
                }
            }
        }
    }
}

@Composable
private fun Segmento(
    rotulo: String,
    estilo: TextStyle,
    rola: Boolean,
    ativo: Boolean,
    largura: Dp,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val c = MaterialTheme.colorScheme
    val cor by animateColorAsState(if (ativo) c.onSecondary else c.onSurfaceVariant, Movimento.medio(), label = "faixa_texto")
    Box(
        modifier
            .width(largura)
            .height(ALTURA)
            .clip(CircleShape)
            .selectable(ativo, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // Na faixa que rola, o texto tem o tamanho medido; nas outras, encolhe se faltar espaço.
        if (rola) {
            Text(rotulo, style = estilo, color = cor, maxLines = 1, softWrap = false)
        } else {
            LinhaUnica(rotulo, estilo.copy(color = cor), Modifier.padding(horizontal = 4.dp))
        }
    }
}
