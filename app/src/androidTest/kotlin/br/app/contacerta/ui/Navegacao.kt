package br.app.contacerta.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.ui.components.TagsPeriodo
import br.app.contacerta.ui.inicio.TagsInicio
import br.app.contacerta.ui.navigation.Destino

private const val ESPERA_TELA_MS = 10_000L

/** Espera o Início aparecer com os dados, por exemplo depois da primeira abertura. */
fun AndroidComposeTestRule<*, out ComponentActivity>.esperarInicio() {
    waitUntil(ESPERA_TELA_MS) { onAllNodesWithTag(TagsInicio.VER_TODAS).fetchSemanticsNodes().isNotEmpty() }
}

/** Toca numa aba da barra inferior. */
fun AndroidComposeTestRule<*, out ComponentActivity>.abrirAba(destino: Destino) {
    onNodeWithTag(destino.tag).performClick()
    waitForIdle()
}

/** Abre a regra 50/30/20, que fica dentro da aba Relatórios (spec 019). */
fun AndroidComposeTestRule<*, out ComponentActivity>.abrirRegra() {
    abrirAba(Destino.RELATORIOS)
    onNodeWithTag("vista_REGRA").performClick()
    waitForIdle()
}

/** Passa o período do app para "Tudo"; ao abrir, ele fica no mês atual (spec 019). */
fun AndroidComposeTestRule<*, out ComponentActivity>.verTodoOPeriodo() {
    onNodeWithTag(TagsPeriodo.modo(ModoPeriodo.TUDO)).performClick()
    waitForIdle()
}

/** Abre a lista completa, pelo "Ver todas" do Início. */
fun AndroidComposeTestRule<*, out ComponentActivity>.abrirLancamentos() = abrirPeloInicio(TagsInicio.VER_TODAS)

/** Abre a tela "Mais", pelo menu no topo do Início. */
fun AndroidComposeTestRule<*, out ComponentActivity>.abrirMais() = abrirPeloInicio(TagsInicio.MENU)

// Ação do botão, e não toque por coordenada: em telas pequenas ele pode estar sob a snackbar.
private fun AndroidComposeTestRule<*, out ComponentActivity>.abrirPeloInicio(tag: String) {
    abrirAba(Destino.INICIO)
    esperarInicio()
    onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
    waitForIdle()
}
