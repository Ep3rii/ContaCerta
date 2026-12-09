package br.app.contacerta.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import br.app.contacerta.ui.theme.Movimento

/**
 * Transições entre telas (spec 007). Cada tela tem fundo próprio, então nunca aparecem duas sobrepostas:
 * - entre as abas da barra inferior, a troca só esmaece, rápido;
 * - ao abrir uma tela, ela entra deslizando inteira, opaca, por cima da anterior, que fica parada;
 * - ao voltar, ela sai deslizando e revela a anterior inteira, como no gesto de voltar do Android. Sem esmaecer: uma tela
 *   semitransparente deixaria ver a outra através dela.
 */
internal object TransicoesDeTela {
    private val AnimatedContentTransitionScope<NavBackStackEntry>.entreAbas: Boolean
        get() = ehAba(initialState) && ehAba(targetState)

    private fun ehAba(entrada: NavBackStackEntry): Boolean = Destino.entries.any { it.rota == entrada.destination.route }

    val entrar: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (entreAbas) {
            fadeIn(Movimento.curto())
        } else {
            slideInHorizontally(Movimento.medio()) { it }
        }
    }

    val sair: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (entreAbas) fadeOut(Movimento.curto()) else ExitTransition.KeepUntilTransitionsFinished
    }

    val voltarEntrar: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (entreAbas) fadeIn(Movimento.curto()) else EnterTransition.None
    }

    val voltarSair: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (entreAbas) {
            fadeOut(Movimento.curto())
        } else {
            slideOutHorizontally(Movimento.medio()) { it }
        }
    }

    /** Gesto de voltar do Android: a tela acompanha o dedo com o mesmo deslize do botão voltar, sem encolher. */
    val gestoEntrar: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> EnterTransition = { voltarEntrar() }

    val gestoSair: AnimatedContentTransitionScope<NavBackStackEntry>.(Int) -> ExitTransition = { voltarSair() }
}
