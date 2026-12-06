package br.app.contacerta.ui.lancamentos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import br.app.contacerta.MainActivity
import br.app.contacerta.ui.fecharTeclado
import br.app.contacerta.ui.navigation.TAG_NOVO_LANCAMENTO
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** T077 — consulta de lançamentos de ponta a ponta (US3-1 a US3-5), com banco em memória (TesteDataModule). */
@HiltAndroidTest
class FiltrosFluxoTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val espera = 5_000L

    @Before
    fun setUp() {
        hilt.inject()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Usar lista sugerida").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Usar lista sugerida").performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Lançamentos").fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasText("Lançamentos") and hasClickAction()).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Nenhum lançamento ainda").fetchSemanticsNodes().isNotEmpty() }
        lancar("Supermercado Pão de Açúcar", "Alimentação", "100")
        lancar("Padaria", "Alimentação", "20")
        lancar("Cinema", "Lazer e Bem-estar", "50")
        esperarTexto("3 encontrados")
    }

    private fun esperarTexto(texto: String) {
        compose.waitUntil(espera) { compose.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun esperarSumir(texto: String) {
        compose.waitUntil(espera) { compose.onAllNodesWithText(texto).fetchSemanticsNodes().isEmpty() }
    }

    private fun lancar(
        descricao: String,
        categoria: String,
        valor: String,
    ) {
        compose.onNodeWithTag(TAG_NOVO_LANCAMENTO).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsFormulario.SALVAR).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(TagsFormulario.DESCRICAO).performTextInput(descricao)
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsFormulario.CATEGORIA).performScrollTo().performClick()
        compose.onNode(hasText(categoria) and hasClickAction()).performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(TagsFormulario.VALOR).performTextInput(valor)
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsFormulario.SALVAR).performScrollTo().performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsFormulario.SALVAR).fetchSemanticsNodes().isEmpty() }
        compose.fecharTeclado()
        // Espera a transição de volta para a lista terminar antes do próximo passo.
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsLista.BUSCA).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }

    /** Digita na busca depois de dar foco ao campo. */
    private fun buscar(texto: String) {
        compose.onNodeWithTag(TagsLista.BUSCA).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(TagsLista.BUSCA).performTextInput(texto)
        compose.fecharTeclado()
    }

    /** Posição vertical do item na tela, para conferir a ordem. */
    private fun topo(texto: String) = compose.onNodeWithText(texto).fetchSemanticsNode().boundsInRoot.top

    @Test
    fun buscaIgnoraAcentosEMostraTotais() {
        buscar("PAO")
        esperarTexto("1 encontrado")
        compose.onNodeWithText("Supermercado Pão de Açúcar").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("Padaria").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Saídas R$ 100,00", substring = true).assertIsDisplayed()

        compose.onNodeWithTag(TagsLista.BUSCA).performTextClearance()
        compose.fecharTeclado()
        esperarTexto("3 encontrados")
        compose.onNodeWithText("Saídas R$ 170,00", substring = true).assertIsDisplayed()
    }

    @Test
    fun ordenarPorSaidaEInverter() {
        compose.onNodeWithTag(TagsLista.ORDEM_SAIDA).performClick()
        compose.waitForIdle()
        assertTrue(topo("Supermercado Pão de Açúcar") < topo("Cinema"))
        assertTrue(topo("Cinema") < topo("Padaria"))

        compose.onNodeWithTag(TagsLista.ORDEM_SAIDA).performClick()
        compose.waitForIdle()
        assertTrue(topo("Padaria") < topo("Cinema"))
        assertTrue(topo("Cinema") < topo("Supermercado Pão de Açúcar"))
    }

    @Test
    fun filtroPorCategoriaELimparFiltros() {
        compose.onNodeWithTag(TagsLista.FILTROS).performClick()
        compose.onNodeWithTag(TagsFiltros.CATEGORIA).performClick()
        compose.onNode(hasText("Lazer e Bem-estar") and hasClickAction()).performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(TagsFiltros.FECHAR).performScrollTo().performClick()
        esperarTexto("1 encontrado")
        compose.onNodeWithText("Cinema").assertIsDisplayed()
        compose.onNodeWithText("Filtros (1)").assertIsDisplayed()

        // Busca combinada com o filtro: nenhum resultado, com atalho para limpar.
        buscar("padaria")
        esperarTexto("Nenhum lançamento encontrado")

        compose.onNodeWithTag(TagsLista.LIMPAR).performClick()
        esperarTexto("3 encontrados")
        esperarSumir("Filtros (2)")
        compose.onNodeWithText("Filtros").assertIsDisplayed()
    }
}
