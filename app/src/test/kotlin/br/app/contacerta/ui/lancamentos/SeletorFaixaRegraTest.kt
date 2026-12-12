package br.app.contacerta.ui.lancamentos

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.lancamento.ErroCampo
import br.app.contacerta.domain.lancamento.FormularioLancamento
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.testutil.Dados
import br.app.contacerta.ui.theme.ContaCertaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Spec 005, US1: a regra 50/30/20 é pedida só nas saídas, com as quatro opções. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h500dp-xxhdpi")
class SeletorFaixaRegraTest {
    @get:Rule
    val compose = createComposeRule()

    private val escolhidas = mutableListOf<FaixaRegra>()

    private fun abrir(estado: FormUiState) =
        compose.setContent {
            ContaCertaTheme {
                LancamentoFormConteudo(
                    estado.copy(carregando = false, grupos = listOf(Dados.necessidades, Dados.desejos)),
                    AcoesForm(onFaixa = { escolhidas += it }),
                )
            }
        }

    private fun opcao(f: FaixaRegra): SemanticsNodeInteraction = compose.onNodeWithTag(TagsFormulario.faixa(f))

    @Test
    fun `saida mostra a faixa marcada e as quatro opcoes`() {
        // Categoria que pede a escolha em cada lançamento: as quatro opções aparecem.
        abrir(FormUiState(form = FormularioLancamento(categoriaId = SEM_FAIXA, grupoId = Dados.necessidades.id)))
        opcao(FaixaRegra.NECESSIDADES).performScrollTo().assertIsSelected()
        FaixaRegra.entries.forEach { opcao(it).performScrollTo().performClick() }
        assertEquals(FaixaRegra.entries.toList(), escolhidas)
    }

    @Test
    fun `so falta a regra - a tela rola ate o erro`() {
        abrir(
            FormUiState(
                form = FormularioLancamento(categoriaId = SEM_FAIXA),
                erros = mapOf(CampoLancamento.GRUPO to ErroCampo.OBRIGATORIO),
            ),
        )
        compose.onNodeWithText("Campo obrigatório").assertIsDisplayed()
    }

    @Test
    fun `sem categoria a regra nao aparece (spec 021)`() {
        abrir(FormUiState(form = FormularioLancamento(grupoId = Dados.necessidades.id)))
        opcao(FaixaRegra.DESEJOS).assertDoesNotExist()
    }

    @Test
    fun `entrada nao mostra a regra`() {
        abrir(FormUiState(form = FormularioLancamento(tipo = TipoLancamento.ENTRADA, grupoId = Dados.necessidades.id)))
        opcao(FaixaRegra.DESEJOS).assertDoesNotExist()
    }

    private companion object {
        /** Categoria fora da lista, sem faixa própria. */
        const val SEM_FAIXA = "c-sem-faixa"
    }
}
