package br.app.contacerta.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.printToString
import br.app.contacerta.ui.lancamentos.TagsFormulario

private const val ESPERA_SALVAR_MS = 10_000L

/**
 * Aciona "Salvar" no formulário de lançamento e espera ele fechar. Usa a ação do botão, e não um toque por
 * coordenada: no emulador do CI o teclado pode abrir ou fechar nesse instante e deslocar a tela, e o toque
 * cai em outro lugar. Se o formulário não fechar, a falha mostra a tela (ex.: um erro de validação).
 */
fun AndroidComposeTestRule<*, out ComponentActivity>.salvarFormulario() {
    fecharTeclado()
    onNodeWithTag(TagsFormulario.SALVAR).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    try {
        waitUntil(ESPERA_SALVAR_MS) { onAllNodesWithTag(TagsFormulario.SALVAR).fetchSemanticsNodes().isEmpty() }
    } catch (e: ComposeTimeoutException) {
        throw AssertionError("o formulário não fechou ao salvar: " + onRoot().printToString(), e)
    }
    fecharTeclado()
}
