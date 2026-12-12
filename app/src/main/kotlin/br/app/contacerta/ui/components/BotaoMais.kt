package br.app.contacerta.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R

/**
 * Abre a tela Mais (sincronização, backup, categorias, planilhas). A navegação fornece nas abas principais, para o
 * menu estar no topo de todas elas (spec 015, C2); fora delas fica nulo e o botão não aparece.
 */
val LocalAbrirMais = staticCompositionLocalOf<(() -> Unit)?> { null }

/** Etiqueta do botão de menu, para os testes. */
const val TAG_BOTAO_MAIS = "botao_mais"

/** Botão ≡ do topo das abas; não aparece quando a tela não está numa aba principal. */
@Composable
fun BotaoMais() {
    val abrir = LocalAbrirMais.current ?: return
    IconButton(onClick = abrir, modifier = Modifier.testTag(TAG_BOTAO_MAIS)) {
        Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.inicio_menu))
    }
}
