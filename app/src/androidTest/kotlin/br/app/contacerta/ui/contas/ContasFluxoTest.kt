package br.app.contacerta.ui.contas

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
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
import br.app.contacerta.ui.abrirAba
import br.app.contacerta.ui.abrirLancamentos
import br.app.contacerta.ui.abrirMais
import br.app.contacerta.ui.cadastros.TagsCadastros
import br.app.contacerta.ui.cadastros.TagsContaEdit
import br.app.contacerta.ui.cadastros.TagsExcluirCadastro
import br.app.contacerta.ui.components.TAG_FAIXA_ESCOLHIDA
import br.app.contacerta.ui.esperarInicio
import br.app.contacerta.ui.fecharTeclado
import br.app.contacerta.ui.lancamentos.TagsFormulario
import br.app.contacerta.ui.mais.TagsMais
import br.app.contacerta.ui.navigation.Destino
import br.app.contacerta.ui.navigation.TAG_NOVO_LANCAMENTO
import br.app.contacerta.ui.salvarFormulario
import br.app.contacerta.ui.sincronizacao.TagsSincronizacao
import br.app.contacerta.ui.usarListaSugerida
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
        compose.usarListaSugerida()
        compose.esperarInicio()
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
        compose.onNodeWithTag(TagsFormulario.VALOR).performTextInput(valor + "00")
        compose.salvarFormulario()
    }

    private fun novaConta(
        nome: String,
        saldo: String,
    ) {
        compose.abrirAba(Destino.CONTAS)
        esperarTag(TagsContas.NOVA)
        compose.onNodeWithTag(TagsContas.NOVA).performClick()
        esperarTag(TagsContaEdit.SALVAR)
        compose.onNodeWithTag(TagsContaEdit.NOME).performTextInput(nome)
        compose.onNodeWithTag(TagsContaEdit.SALDO).performTextInput(saldo + "00")
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsContaEdit.SALVAR).performScrollTo().performClick()
        esperarTag(TagsContas.NOVA)
    }

    @Test
    fun carteiraComSaldoInicialECardAbreAListaFiltrada() {
        novaConta("Carteira", "100")
        lancarSaida("Carteira", "Alimentação", "30")
        compose.abrirAba(Destino.CONTAS)
        rolarAte("Carteira")
        // US5-5: saldo atual = 100 − 30.
        val linha = hasText("Carteira") and hasText("R$ 70,00") and hasClickAction()
        // Ação semântica de clique: a linha pode ficar no rodapé, sob a snackbar.
        compose.onNode(linha).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        // US5-6: a lista abre filtrada pela conta.
        // Spec 007: a lista vira o extrato do banco, com os totais do período no topo.
        esperarTexto("1 lançamento no período")
        // O banco é o assunto do extrato, não um filtro: nada de "Filtros (1)" nem "Limpar filtros".
        compose.onNodeWithText("Filtros").assertIsDisplayed()
        check(compose.onAllNodesWithText("Limpar filtros").fetchSemanticsNodes().isEmpty()) { "Limpar filtros no extrato" }
    }

    @Test
    fun movimentoTransferenciaESincronizacaoPelaAbaContas() {
        compose.abrirAba(Destino.CONTAS)
        tocarEmContas(TagsContas.MOVIMENTO)
        // US5-5: entradas e saídas do período, com o consolidado no topo.
        esperarTexto("Todas as contas")
        compose.onNodeWithContentDescription("Voltar").performClick()
        tocarEmContas(TagsContas.TRANSFERIR)
        esperarTag(TagsFormulario.CONTA_DESTINO)
        compose.fecharTeclado()
        compose.onNodeWithContentDescription("Voltar").performClick()
        // Ligar exige escolher o arquivo e a senha: o interruptor abre a tela da sincronização.
        tocarEmContas(TagsSincronizacao.INTERRUPTOR)
        esperarTag(TagsSincronizacao.CRIAR)
        compose.onNodeWithContentDescription("Voltar").performClick()
        esperarTag(TagsSincronizacao.INTERRUPTOR)
    }

    private fun tocarEmContas(tag: String) {
        // A lista mantém a rolagem ao voltar: o topo pode não estar composto. Espera a tela anterior sair.
        compose.waitUntil(espera) {
            compose.onAllNodes(hasContentDescription("Voltar")).fetchSemanticsNodes().isEmpty() &&
                compose.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasTestTag(tag))
        compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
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
        lancarSaida(null, "Transporte", "45")
        compose.abrirMais()
        compose.onNodeWithTag(TagsMais.CATEGORIAS).performScrollTo().performClick()
        rolarAte("Transporte")
        compose.onNode(hasText("Transporte", substring = true) and hasClickAction()).performClick()
        esperarTag(TagsCadastros.EXCLUIR)
        compose.onNodeWithTag(TagsCadastros.EXCLUIR).performScrollTo().performClick()
        // US5-3: em uso, pede destino (ou oferece arquivar).
        esperarTexto("1 lançamento usa este cadastro")
        compose.onNodeWithTag(TagsExcluirCadastro.ARQUIVAR).assertIsDisplayed()
        escolher(TagsExcluirCadastro.DESTINO, "Alimentação", rolar = false)
        compose.onNodeWithTag(TagsExcluirCadastro.CONFIRMAR).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Transporte").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithContentDescription("Voltar").performClick()
        compose.abrirLancamentos()
        esperarTexto("Alimentação")
    }

    @Test
    fun regraDaCategoriaJaVemMarcadaNoFormulario() {
        compose.abrirMais()
        compose.onNodeWithTag(TagsMais.CATEGORIAS).performScrollTo().performClick()
        rolarAte("Transporte")
        compose.onNode(hasText("Transporte", substring = true) and hasClickAction()).performClick()
        esperarTag(TagsCadastros.REGRA)
        compose.onNodeWithTag(TagsCadastros.REGRA).performClick()
        compose.onNode(hasText("Desejos") and hasClickAction()).performClick()
        compose.onNodeWithTag(TagsCadastros.SALVAR).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsCadastros.SALVAR).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithContentDescription("Voltar").performClick()
        // US5-4: nova saída em "Transporte" já vem em Desejos.
        compose.abrirLancamentos()
        esperarTag(TAG_NOVO_LANCAMENTO)
        compose.onNodeWithTag(TAG_NOVO_LANCAMENTO).performClick()
        esperarTag(TagsFormulario.SALVAR)
        escolher(TagsFormulario.CATEGORIA, "Transporte")
        // Spec 017: a faixa definida pela categoria aparece numa linha compacta.
        compose.onNodeWithTag(TAG_FAIXA_ESCOLHIDA).performScrollTo().assertTextEquals("Desejos")
    }
}
