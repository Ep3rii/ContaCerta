package br.app.contacerta.ui.visaogeral

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import br.app.contacerta.MainActivity
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.ui.abrirAba
import br.app.contacerta.ui.components.TagsPeriodo
import br.app.contacerta.ui.esperarInicio
import br.app.contacerta.ui.fecharTeclado
import br.app.contacerta.ui.lancamentos.TagsFormulario
import br.app.contacerta.ui.navigation.Destino
import br.app.contacerta.ui.navigation.TAG_NOVO_LANCAMENTO
import br.app.contacerta.ui.salvarFormulario
import br.app.contacerta.ui.usarListaSugerida
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** T062 — visão geral: estado vazio, indicadores após lançar, troca de período e período lembrado. */
@HiltAndroidTest
class VisaoGeralFluxoTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val espera = 5_000L

    @Before
    fun setUp() {
        hilt.inject()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Usar lista sugerida").fetchSemanticsNodes().isNotEmpty() }
        compose.usarListaSugerida()
        compose.esperarInicio()
        compose.abrirAba(Destino.RELATORIOS)
        compose.waitUntil(espera) { compose.onAllNodesWithText("Nada para mostrar neste período").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun lancarSaida(
        descricao: String,
        valor: String,
    ) {
        compose.onNodeWithTag(TAG_NOVO_LANCAMENTO).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsFormulario.SALVAR).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(TagsFormulario.DESCRICAO).performTextInput(descricao)
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsFormulario.CATEGORIA).performScrollTo().performClick()
        compose.onNode(hasText("Alimentação") and hasClickAction()).performClick()
        compose.onNodeWithTag(TagsFormulario.VALOR).performTextInput(valor + "00")
        compose.salvarFormulario()
    }

    @Test
    fun indicadoresAparecemDepoisDeLancar() {
        lancarSaida("Mercado", "100")
        compose.waitUntil(espera) { compose.onAllNodesWithText("Despesas").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText("R$ 100,00")[0].assertIsDisplayed()
        compose.onAllNodesWithText("−R$ 100,00")[0].assertIsDisplayed()
        compose.onNodeWithText("Despesas por categoria").performScrollTo().assertIsDisplayed()
        // Spec 014: o mesmo gasto aparece entre os maiores do período.
        compose.onNodeWithText("Maiores gastos").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun mesComAnoTodosEscolheOAnoMaisRecenteEPeriodoELembrado() {
        lancarSaida("Mercado", "100")
        compose.onNodeWithTag(TagsPeriodo.ESCOLHER).performClick()
        compose.onNodeWithTag(TagsPeriodo.MES).performClick()
        compose.onNodeWithTag("${TagsPeriodo.MES}:3").performClick()
        compose.onNodeWithTag(TagsPeriodo.OK).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Março de", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Março de", substring = true).assertIsDisplayed()

        compose.activityRule.scenario.recreate()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Março de", substring = true).fetchSemanticsNodes().isNotEmpty() }

        // Semana e datas escolhidas (spec 003). Vindo de outro modo, o calendário abre vazio e um atalho preenche De e
        // Até (spec 020).
        compose.onNodeWithTag(TagsPeriodo.modo(ModoPeriodo.SEMANA)).performScrollTo().performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Março de", substring = true).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag(TagsPeriodo.modo(ModoPeriodo.PERSONALIZADO)).performScrollTo().performClick()
        compose.onNodeWithTag(TagsPeriodo.DATAS_OK).assertIsNotEnabled()
        compose.onNodeWithTag(TagsPeriodo.atalho("ULTIMOS_7_DIAS")).performClick()
        compose.onNodeWithTag(TagsPeriodo.DATAS_OK).performClick()
        compose.waitUntil(espera) {
            compose.onAllNodes(hasTestTag(TagsPeriodo.modo(ModoPeriodo.PERSONALIZADO)) and isSelected()).fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithTag(TagsPeriodo.modo(ModoPeriodo.TUDO)).performScrollTo().performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Todo o período").fetchSemanticsNodes().isNotEmpty() }
    }
}
