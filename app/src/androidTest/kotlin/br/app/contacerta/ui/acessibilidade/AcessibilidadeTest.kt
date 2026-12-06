package br.app.contacerta.ui.acessibilidade

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import br.app.contacerta.MainActivity
import br.app.contacerta.ui.mais.TagsMais
import br.app.contacerta.ui.navigation.TAG_NOVO_LANCAMENTO
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * T166 — verificações automáticas de acessibilidade (Accessibility Test Framework: rótulos, alvos de toque
 * ≥ 48dp, contraste) em todas as telas principais, nos temas do aparelho (SC-009, FR-037).
 */
@HiltAndroidTest
class AcessibilidadeTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val espera = 10_000L

    @Before
    fun setUp() {
        hilt.inject()
        compose.enableAccessibilityChecks()
    }

    private fun esperarTexto(texto: String) {
        compose.waitUntil(espera) { compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun conferir() {
        compose.waitForIdle()
        compose.onRoot().tryPerformAccessibilityChecks()
    }

    private fun aba(nome: String) {
        compose.onNode(hasText(nome) and hasClickAction()).performClick()
        conferir()
    }

    private fun mais(tag: String) {
        aba("Mais")
        compose.waitUntil(espera) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        conferir()
        compose.onNodeWithContentDescription("Voltar").performClick()
    }

    @Test
    fun telasPrincipaisPassamNasVerificacoes() {
        esperarTexto("Usar lista sugerida")
        conferir()
        compose.onNodeWithText("Usar lista sugerida").performClick()
        esperarTexto("Mais")
        conferir()
        aba("Lançamentos")
        aba("Contas")
        aba("Categorias")
        mais(TagsMais.CONTA)
        mais(TagsMais.SEGURANCA)
        mais(TagsMais.CATEGORIAS)
        mais(TagsMais.GRUPOS)
        mais(TagsMais.METAS)
        mais(TagsMais.IMPORTAR)
        mais(TagsMais.SOBRE)
        aba("Visão geral")
        compose.onNodeWithTag(TAG_NOVO_LANCAMENTO).performClick()
        conferir()
    }
}
