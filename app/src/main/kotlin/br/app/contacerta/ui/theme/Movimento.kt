package br.app.contacerta.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween

/**
 * Tempos e curvas das animações do app, num só lugar (spec 006, FR-009): nenhuma passa de 300 ms. Com "Remover animações"
 * ligado no Android, o Compose as termina na hora.
 */
object Movimento {
    const val CURTO_MS = 150
    const val MEDIO_MS = 250

    /** Curva padrão, para elementos que entram ou mudam de tamanho. */
    fun <T> medio(): FiniteAnimationSpec<T> = tween(MEDIO_MS, easing = FastOutSlowInEasing)

    /** Saídas e trocas rápidas. */
    fun <T> curto(): FiniteAnimationSpec<T> = tween(CURTO_MS, easing = FastOutSlowInEasing)
}
