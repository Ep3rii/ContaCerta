package br.app.contacerta.ui.categorias

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import br.app.contacerta.MainActivity
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.ui.abrirAba
import br.app.contacerta.ui.esperarInicio
import br.app.contacerta.ui.fecharTeclado
import br.app.contacerta.ui.lancamentos.TagsFormulario
import br.app.contacerta.ui.mais.TagsMetas
import br.app.contacerta.ui.navigation.Destino
import br.app.contacerta.ui.navigation.TAG_NOVO_LANCAMENTO
import br.app.contacerta.ui.salvarFormulario
import br.app.contacerta.ui.usarListaSugerida
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** T123 — regra 50/30/20 de ponta a ponta (US6-1 a US6-5), com o cenário do quickstart. */
@HiltAndroidTest
class CategoriasFluxoTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val espera = 10_000L

    @Before
    fun setUp() {
        hilt.inject()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Usar lista sugerida").fetchSemanticsNodes().isNotEmpty() }
        compose.usarListaSugerida()
        compose.esperarInicio()
    }

    private fun esperarTexto(texto: String) {
        compose.waitUntil(espera) { compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun esperarTag(tag: String) {
        compose.waitUntil(espera) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun escolher(
        tag: String,
        opcao: String,
    ) {
        compose.fecharTeclado()
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.onAllNodes(hasText(opcao) and hasClickAction()).onLast().performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun lancar(
        tipo: String?,
        categoria: String,
        valor: String,
        faixa: FaixaRegra? = null,
    ) {
        compose.onNodeWithTag(TAG_NOVO_LANCAMENTO).performClick()
        esperarTag(TagsFormulario.SALVAR)
        tipo?.let { compose.onNodeWithText(it).performClick() }
        compose.onNodeWithTag(TagsFormulario.DESCRICAO).performTextInput(categoria)
        escolher(TagsFormulario.CATEGORIA, categoria)
        faixa?.let {
            // Spec 017: com a faixa definida pela categoria, as opções ficam atrás de "Mudar".
            if (compose.onAllNodesWithTag(TagsFormulario.faixa(it)).fetchSemanticsNodes().isEmpty()) {
                compose.onNodeWithText("Mudar").performScrollTo().performClick()
            }
            compose.onNodeWithTag(TagsFormulario.faixa(it)).performScrollTo().performClick()
        }
        compose.onNodeWithTag(TagsFormulario.VALOR).performScrollTo().performTextInput(valor + "00")
        compose.salvarFormulario()
    }

    private fun faixa(
        f: FaixaRegra,
        trecho: String,
    ) {
        compose.waitUntil(espera) {
            compose.onAllNodes(
                hasTestTag(TagsCategorias.faixa(f)) and hasContentDescription(trecho, substring = true),
            ).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun semReceitasMostraAvisoEAlertaNeutro() {
        compose.abrirAba(Destino.REGRA)
        esperarTag(TagsCategorias.SEM_RECEITAS)
        esperarTexto("Nenhum alerta para este período")
    }

    @Test
    fun cenarioDoQuickstartAlertasDetalheEMetas() {
        lancar("Entrada", "Salário", "10000")
        lancar(null, "Moradia", "6000")
        lancar(null, "Lazer", "2000")
        lancar(null, "Investimentos", "1000", faixa = FaixaRegra.FUTURO)
        compose.abrirAba(Destino.REGRA)
        // US6-1: percentuais sobre as receitas e sinalização.
        faixa(FaixaRegra.NECESSIDADES, "60%")
        faixa(FaixaRegra.NECESSIDADES, "Fora da meta")
        faixa(FaixaRegra.DESEJOS, "Dentro da meta")
        faixa(FaixaRegra.FUTURO, "10%")
        // US6-3: alertas.
        esperarTexto("Sobraram R$ 1.000,00")
        esperarTexto("A maior despesa é Moradia")
        esperarTexto("Futuro: só 10% da renda")
        esperarTexto("Necessidades: 60% da renda")
        // US6-4: detalhe por subcategoria.
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("Moradia"))
        // Ação semântica de clique: o item fica no rodapé, onde a snackbar "Lançamento salvo" ainda pode estar.
        compose.onNode(hasText("Moradia", substring = true) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        esperarTexto("Sem subcategoria")
        compose.onNodeWithContentDescription("Voltar").performClick()
        // US6-5: metas 60/20/20.
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag(TagsCategorias.AJUSTAR_METAS))
        compose.onNodeWithTag(TagsCategorias.AJUSTAR_METAS).performClick()
        esperarTag(TagsMetas.SALVAR)
        compose.onNodeWithTag(TagsMetas.campo(FaixaRegra.NECESSIDADES)).performTextClearance()
        compose.onNodeWithTag(TagsMetas.campo(FaixaRegra.NECESSIDADES)).performTextInput("60")
        esperarTexto("agora somam 110%")
        compose.onNodeWithTag(TagsMetas.campo(FaixaRegra.DESEJOS)).performTextClearance()
        compose.onNodeWithTag(TagsMetas.campo(FaixaRegra.DESEJOS)).performTextInput("20")
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsMetas.SOMA).assert(hasText("Soma: 100%"))
        compose.onNodeWithTag(TagsMetas.SALVAR).performClick()
        faixa(FaixaRegra.NECESSIDADES, "Dentro da meta")
        compose.waitUntil(espera) { compose.onAllNodesWithText("Necessidades: ", substring = true).fetchSemanticsNodes().isEmpty() }
    }
}
