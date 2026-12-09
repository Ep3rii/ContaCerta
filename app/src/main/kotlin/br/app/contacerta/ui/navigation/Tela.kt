package br.app.contacerta.ui.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import br.app.contacerta.ui.components.Fundo

/** Destino de navegação com fundo opaco: na transição, a tela de trás nunca aparece através desta. */
internal fun NavGraphBuilder.tela(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    composable(route, arguments) { entrada -> Fundo(Modifier.fillMaxSize()) { content(entrada) } }
}
