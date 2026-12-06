package br.app.contacerta.ui.contas

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import br.app.contacerta.MainActivity
import br.app.contacerta.ui.cadastros.TagsCadastros
import br.app.contacerta.ui.cadastros.TagsContaEdit
import br.app.contacerta.ui.cadastros.TagsExcluirCadastro
import br.app.contacerta.ui.fecharTeclado
import br.app.contacerta.ui.lancamentos.TagsFormulario
import br.app.contacerta.ui.mais.TagsMais
import br.app.contacerta.ui.navigation.TAG_NOVO_LANCAMENTO
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** T110 — contas e cadastros de ponta a ponta (US5-1 a US5-6), com banco em memória. */
@HiltAndroidTest
class ContasFluxoTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val espera = 10_000L

    @Before
    fun setUp() {
        hilt.inject()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Usar lista sugerida").fetchSemanticsNodes().isNotEmpty() }
        // US5-1: começa com a lista sugerida.
        compose.onNodeWithText("Usar lista sugerida").performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Contas").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun esperarTexto(texto: String) {
        compose.waitUntil(espera) { compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Rola a primeira lista rolável até um item com [texto] (listas preguiçosas só compõem o que está visível). */
    private fun rolarAte(texto: String) {
        compose.waitUntil(espera) { compose.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(texto, substring = true))
    }

    private fun esperarTag(tag: String) {
        compose.waitUntil(espera) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun aba(nome: String) {
        compose.onNode(hasText(nome) and hasClickAction()).performClick()
    }

    private fun escolher(
        tag: String,
        opcao: String,
        rolar: Boolean = true,
    ) {
        compose.fecharTeclado()
        if (rolar) compose.onNodeWithTag(tag).performScrollTo()
        compose.onNodeWithTag(tag).performClick()
        // A opção do menu é a última composta (o campo pode mostrar o mesmo texto).
        val item = compose.onAllNodes(hasText(opcao) and hasClickAction()).onLast()
        if (rolar) item.performScrollTo()
        item.performClick()
        compose.waitForIdle()
    }

    private fun lancarSaida(
        conta: String?,
        categoria: String,
        valor: String,
    ) {
        compose.onNodeWithTag(TAG_NOVO_LANCAMENTO).performClick()
        esperarTag(TagsFormulario.SALVAR)
        conta?.let { escolher(TagsFormulario.CONTA, it) }
        compose.onNodeWithTag(TagsFormulario.DESCRICAO).performTextInput("Compra")
        escolher(TagsFormulario.CATEGORIA, categoria)
        compose.onNodeWithTag(TagsFormulario.VALOR).performTextInput(valor)
        compose.fecharTeclado()
        salvarFormulario()
        compose.fecharTeclado()
    }

    /**
     * Toca em "Salvar" e espera o formulário fechar. No emulador do CI o toque às vezes chega enquanto o
     * teclado ainda está fechando e se perde: se o formulário continuar aberto, toca de novo (o primeiro
     * toque não foi processado, então não há gravação duplicada). Se ainda assim não fechar, a falha mostra
     * a árvore da tela (ex.: um erro de validação).
     */
    private fun salvarFormulario() {
        fun aberto() = compose.onAllNodesWithTag(TagsFormulario.SALVAR).fetchSemanticsNodes().isNotEmpty()
        repeat(TENTATIVAS_SALVAR) {
            if (aberto()) {
                compose.onNodeWithTag(TagsFormulario.SALVAR).performScrollTo().performClick()
                runCatching { compose.waitUntil(espera) { !aberto() } }
            }
        }
        check(!aberto()) { "o formulário não fechou ao salvar: " + compose.onRoot().printToString() }
    }

    private fun novaConta(
        nome: String,
        saldo: String,
    ) {
        aba("Contas")
        esperarTag(TagsContas.NOVA)
        compose.onNodeWithTag(TagsContas.NOVA).performClick()
        esperarTag(TagsContaEdit.SALVAR)
        compose.onNodeWithTag(TagsContaEdit.NOME).performTextInput(nome)
        compose.onNodeWithTag(TagsContaEdit.SALDO).performTextInput(saldo)
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsContaEdit.SALVAR).performScrollTo().performClick()
        esperarTag(TagsContas.NOVA)
    }

    @Test
    fun carteiraComSaldoInicialECardAbreAListaFiltrada() {
        novaConta("Carteira", "100")
        lancarSaida("Carteira", "Alimentação", "30")
        aba("Contas")
        rolarAte("Carteira")
        // US5-5: saldo atual = 100 − 30.
        rolarAte("R$ 70,00")
        compose.onNodeWithText("R$ 70,00").assertIsDisplayed()
        // Ação semântica de clique: o card fica no rodapé, sob a snackbar e o botão flutuante.
        compose.onNode(hasText("R$ 70,00", substring = true) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        // US5-6: a lista abre filtrada pela conta.
        esperarTexto("1 encontrado")
        compose.onNodeWithText("Filtros (1)").assertIsDisplayed()
    }

    @Test
    fun renomearEArquivarConta() {
        novaConta("Carteira", "")
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasContentDescription("Editar Carteira"))
        compose.onNodeWithContentDescription("Editar Carteira").performClick()
        esperarTag(TagsContaEdit.SALVAR)
        compose.onNodeWithTag(TagsContaEdit.NOME).performTextClearance()
        compose.onNodeWithTag(TagsContaEdit.NOME).performTextInput("Carteira física")
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsContaEdit.ARQUIVADA).performScrollTo().performClick()
        compose.onNodeWithTag(TagsContaEdit.SALVAR).performScrollTo().performClick()
        esperarTag(TagsContas.ARQUIVADAS)
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag(TagsContas.ARQUIVADAS))
        compose.onNodeWithTag(TagsContas.ARQUIVADAS).performClick()
        rolarAte("Carteira física")
        // US5-2: conta arquivada some do formulário.
        compose.onNodeWithTag(TAG_NOVO_LANCAMENTO).performClick()
        esperarTag(TagsFormulario.SALVAR)
        compose.onNodeWithTag(TagsFormulario.CONTA).performScrollTo().performClick()
        compose.waitForIdle()
        check(compose.onAllNodesWithText("Carteira física").fetchSemanticsNodes().isEmpty()) { "conta arquivada apareceu no formulário" }
    }

    @Test
    fun excluirCategoriaEmUsoComDestino() {
        lancarSaida(null, "Saúde", "45")
        aba("Mais")
        compose.onNodeWithTag(TagsMais.CATEGORIAS).performScrollTo().performClick()
        rolarAte("Saúde")
        compose.onNode(hasText("Saúde", substring = true) and hasClickAction()).performClick()
        esperarTag(TagsCadastros.EXCLUIR)
        compose.onNodeWithTag(TagsCadastros.EXCLUIR).performClick()
        // US5-3: em uso, pede destino (ou oferece arquivar).
        esperarTexto("1 lançamento usa este cadastro")
        compose.onNodeWithTag(TagsExcluirCadastro.ARQUIVAR).assertIsDisplayed()
        escolher(TagsExcluirCadastro.DESTINO, "Despesas Gerais", rolar = false)
        compose.onNodeWithTag(TagsExcluirCadastro.CONFIRMAR).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Saúde").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithContentDescription("Voltar").performClick()
        aba("Lançamentos")
        esperarTexto("Despesas Gerais")
    }

    @Test
    fun grupoPadraoPreSelecionaNoFormulario() {
        aba("Mais")
        compose.onNodeWithTag(TagsMais.CATEGORIAS).performScrollTo().performClick()
        rolarAte("Saúde")
        compose.onNode(hasText("Saúde", substring = true) and hasClickAction()).performClick()
        esperarTag(TagsCadastros.GRUPO_PADRAO)
        compose.onNodeWithTag(TagsCadastros.GRUPO_PADRAO).performClick()
        compose.onNode(hasText("Desejos") and hasClickAction()).performClick()
        compose.onNodeWithTag(TagsCadastros.SALVAR).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsCadastros.SALVAR).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithContentDescription("Voltar").performClick()
        // US5-4: nova saída em "Saúde" já vem com o grupo "Desejos".
        aba("Lançamentos")
        esperarTag(TAG_NOVO_LANCAMENTO)
        compose.onNodeWithTag(TAG_NOVO_LANCAMENTO).performClick()
        esperarTag(TagsFormulario.SALVAR)
        escolher(TagsFormulario.CATEGORIA, "Saúde")
        compose.onNodeWithTag(TagsFormulario.GRUPO).performScrollTo().assert(hasText("Desejos"))
    }

    private companion object {
        const val TENTATIVAS_SALVAR = 2
    }
}
