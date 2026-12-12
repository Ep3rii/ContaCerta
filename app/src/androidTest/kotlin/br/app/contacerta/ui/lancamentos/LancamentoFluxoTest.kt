package br.app.contacerta.ui.lancamentos

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import br.app.contacerta.MainActivity
import br.app.contacerta.domain.lancamento.EscopoParcela
import br.app.contacerta.ui.abrirLancamentos
import br.app.contacerta.ui.esperarInicio
import br.app.contacerta.ui.fecharTeclado
import br.app.contacerta.ui.navigation.TAG_NOVO_LANCAMENTO
import br.app.contacerta.ui.salvarFormulario
import br.app.contacerta.ui.usarListaSugerida
import br.app.contacerta.ui.verTodoOPeriodo
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** T042 — fluxo US1-1 a US1-6 de ponta a ponta na UI (com banco em memória — TesteDataModule). */
@HiltAndroidTest
class LancamentoFluxoTest {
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
        // A tela inicial é a Visão geral (US2); os fluxos da US1 começam na aba Lançamentos.
        compose.esperarInicio()
        compose.abrirLancamentos()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Nenhum lançamento ainda").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun abrirFormulario() {
        compose.onNodeWithTag(TAG_NOVO_LANCAMENTO).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsFormulario.SALVAR).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Escolhe a opção pelo texto dentro do menu aberto pelo seletor [tag]. */
    private fun escolher(
        tag: String,
        opcao: String,
    ) {
        compose.fecharTeclado()
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.onNode(hasText(opcao) and hasClickAction()).performClick()
    }

    private fun salvarEVoltarParaLista() {
        compose.salvarFormulario()
    }

    @Test
    fun salvarSemCamposMostraErrosNoCampo() {
        abrirFormulario()
        compose.onNodeWithTag(TagsFormulario.SALVAR).performClick()
        // O formulário continua aberto, com erro no campo (o foco pode abrir o teclado).
        compose.fecharTeclado()
        compose.onAllNodesWithText("Campo obrigatório")[0].performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(TagsFormulario.SALVAR).assertIsDisplayed()
    }

    @Test
    fun criarSaidaExcluirComConfirmacaoEDesfazer() {
        abrirFormulario()
        compose.onNodeWithTag(TagsFormulario.DESCRICAO).performTextInput("Supermercado")
        escolher(TagsFormulario.CATEGORIA, "Alimentação")
        compose.onNodeWithTag(TagsFormulario.VALOR).performTextInput("48730")
        salvarEVoltarParaLista()
        // A lista pode ainda estar entrando na tela depois de salvar.
        compose.waitUntil(espera) {
            // O saldo do rodapé também mostra −R$ 487,30: basta uma das ocorrências estar à vista.
            runCatching { compose.onAllNodesWithText("−R$ 487,30")[0].assertIsDisplayed() }.isSuccess
        }

        compose.onNodeWithContentDescription("Editar, Duplicar, Excluir").performClick()
        compose.onNode(hasText("Excluir") and hasClickAction()).performClick()
        // Diálogo mostra descrição, data e valor (US1-5)
        compose.onNodeWithText("Excluir lançamento?").assertIsDisplayed()
        compose.onNode(hasText("Supermercado") and hasAnyAncestor(isDialog())).assertIsDisplayed()
        compose.onNode(hasText("Excluir") and hasClickAction() and hasAnyAncestor(isDialog())).performClick()

        compose.waitUntil(espera) { compose.onAllNodesWithText("Supermercado").fetchSemanticsNodes().isEmpty() }
        compose.waitUntil(espera) {
            runCatching { compose.onNodeWithText("Lançamento excluído").assertIsDisplayed() }.isSuccess
        }
        compose.onNodeWithText("Desfazer").performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithText("−R$ 487,30").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun desfazerLogoDepoisDeSalvarApagaOLancamentoNovo() {
        abrirFormulario()
        compose.onNodeWithTag(TagsFormulario.DESCRICAO).performTextInput("Padaria")
        escolher(TagsFormulario.CATEGORIA, "Alimentação")
        compose.onNodeWithTag(TagsFormulario.VALOR).performTextInput("1250")
        salvarEVoltarParaLista()
        // Spec 019, O5: lançamento novo e simples ganha "Desfazer" no aviso de salvo.
        compose.waitUntil(espera) { runCatching { compose.onNodeWithText("Desfazer").assertIsDisplayed() }.isSuccess }
        compose.onNodeWithText("Desfazer").performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Padaria").fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun repeticaoCriaOsMesesFuturosEExcluirOsProximosEncerra() {
        abrirFormulario()
        compose.onNodeWithTag(TagsFormulario.DESCRICAO).performTextInput("Academia")
        escolher(TagsFormulario.CATEGORIA, "Lazer")
        compose.onNodeWithTag(TagsFormulario.VALOR).performTextInput("9990")
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsFormulario.REPETIR).performScrollTo().performClick()
        compose.onNodeWithTag(TagsFormulario.REPETIR_MESES).performScrollTo().performTextInput("3")
        salvarEVoltarParaLista()
        // Spec 021: os 3 meses já existem; a lista abre no mês atual, então "Tudo" mostra os três.
        compose.verTodoOPeriodo()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Academia").fetchSemanticsNodes().size == 3 }
        compose.onAllNodesWithContentDescription("Editar, Duplicar, Excluir")[1].performClick()
        compose.onNode(hasText("Excluir") and hasClickAction()).performClick()
        compose.onNodeWithTag(TagsFormulario.escopo(EscopoParcela.PROXIMAS)).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Academia").fetchSemanticsNodes().size == 1 }
    }

    @Test
    fun transferenciaApareceComoUmItem() {
        abrirFormulario()
        compose.onNodeWithText("Transferência").performClick()
        escolher(TagsFormulario.CONTA, "Inter")
        escolher(TagsFormulario.CONTA_DESTINO, "Banco do Brasil")
        compose.onNodeWithTag(TagsFormulario.DESCRICAO).performTextInput("Reserva")
        compose.onNodeWithTag(TagsFormulario.VALOR).performTextInput("50000")
        salvarEVoltarParaLista()
        compose.onAllNodesWithText("Reserva").assertCountEquals(1)
        compose.onAllNodesWithText("R$ 500,00").assertCountEquals(1)
        compose.onNodeWithText("Inter → Banco do Brasil", substring = true).assertIsDisplayed()
    }

    @Test
    fun duplicarAbreComOsMesmosDados() {
        abrirFormulario()
        compose.onNodeWithTag(TagsFormulario.DESCRICAO).performTextInput("Academia")
        escolher(TagsFormulario.CATEGORIA, "Transporte")
        compose.onNodeWithTag(TagsFormulario.VALOR).performTextInput("12000")
        salvarEVoltarParaLista()
        compose.onNodeWithContentDescription("Editar, Duplicar, Excluir").performClick()
        compose.onNode(hasText("Duplicar") and hasClickAction()).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsFormulario.SALVAR).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(TagsFormulario.DESCRICAO).assert(hasText("Academia"))
        salvarEVoltarParaLista()
        compose.onAllNodesWithText("Academia").assertCountEquals(2)
    }
}
