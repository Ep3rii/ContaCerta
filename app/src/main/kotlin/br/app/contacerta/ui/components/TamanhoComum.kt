package br.app.contacerta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit

/**
 * Um só tamanho de fonte para vários rótulos lado a lado (spec 018, A6): o [estilo] cresce com a fonte do sistema até
 * [ampliacaoMaxima] e encolhe por igual até o maior dos [textos] caber em [largura]. Assim nenhum rótulo fica maior
 * que o vizinho só por ser mais curto.
 */
@Composable
internal fun tamanhoComum(
    textos: List<String>,
    largura: Dp,
    estilo: TextStyle,
    ampliacaoMaxima: Float,
): TextUnit {
    val densidade = LocalDensity.current
    val medidor = rememberTextMeasurer()
    val escala = densidade.fontScale.coerceAtLeast(1f)
    val teto = estilo.fontSize * (minOf(escala, ampliacaoMaxima) / escala)
    return remember(textos, largura, teto, densidade) {
        val maior = textos.maxOf { medidor.measure(it, estilo.copy(fontSize = teto), maxLines = 1, softWrap = false).size.width }
        val disponivel = with(densidade) { largura.toPx() }
        if (maior <= disponivel) teto else teto * (disponivel / maior * FOLGA)
    }
}

/** Margem para arredondamentos da medição, para o rótulo nunca encostar na borda. */
private const val FOLGA = 0.95f
