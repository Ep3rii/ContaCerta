package br.app.contacerta.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import kotlinx.coroutines.flow.first

/** Tempos da abertura (ms): no total, menos de 1 segundo (FR-010). */
private const val DESENHO_MS = 500
private const val NOME_MS = 180
private const val SAIDA_MS = 200

/**
 * Tela de abertura (spec 006, US6): a logo se desenha, o nome aparece e tudo some quando [pronto] e a animação acabam.
 * Fica por cima do app, que carrega por baixo; não segura toques nem aparece para o leitor de tela. Com "Remover
 * animações" ligado no Android, as animações terminam na hora.
 */
@Composable
fun Abertura(
    pronto: Boolean,
    onConcluir: () -> Unit,
) {
    val desenho = remember { Animatable(0f) }
    val nome = remember { Animatable(0f) }
    val saida = remember { Animatable(1f) }
    val prontoAtual = rememberUpdatedState(pronto)
    LaunchedEffect(Unit) {
        desenho.animateTo(1f, tween(DESENHO_MS, easing = FastOutSlowInEasing))
        nome.animateTo(1f, tween(NOME_MS))
        snapshotFlow { prontoAtual.value }.first { it }
        saida.animateTo(0f, tween(SAIDA_MS))
        onConcluir()
    }
    // Um fundo simples, e não uma Surface, para os toques passarem para o app enquanto a abertura some.
    Box(Modifier.fillMaxSize().alpha(saida.value).background(MaterialTheme.colorScheme.surface).clearAndSetSemantics {}) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LogoContaCerta(
                Modifier.size(96.dp).graphicsLayer {
                    scaleX = 0.9f + 0.1f * desenho.value
                    scaleY = scaleX
                },
                desenho.value,
            )
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.alpha(nome.value).graphicsLayer { translationY = (1f - nome.value) * 12.dp.toPx() },
            )
        }
    }
}
