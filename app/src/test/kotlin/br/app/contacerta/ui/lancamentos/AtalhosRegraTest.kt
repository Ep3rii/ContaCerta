package br.app.contacerta.ui.lancamentos

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.app.contacerta.domain.lancamento.FormularioLancamento
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.testutil.Dados
import br.app.contacerta.ui.theme.ContaCertaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Spec 003, V3: os atalhos da regra 50/30/20 escolhem o grupo da faixa, só nas saídas. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AtalhosRegraTest {
    @get:Rule
    val compose = createComposeRule()

    private val escolhidos = mutableListOf<String>()

    private fun abrir(
        tipo: TipoLancamento,
        grupoId: String,
    ) = compose.setContent {
        val grupos = listOf(Dados.necessidades, Grupo("g-div", "Moradia", FaixaRegra.NECESSIDADES), Dados.desejos)
        ContaCertaTheme {
            LancamentoFormConteudo(
                FormUiState(carregando = false, form = FormularioLancamento(tipo = tipo, grupoId = grupoId), grupos = grupos),
                AcoesForm(onGrupo = { escolhidos += it }),
            )
        }
    }

    private fun tocar(f: FaixaRegra) = compose.onNodeWithTag(TagsFormulario.faixa(f)).performScrollTo().performClick()

    @Test
    fun `atalho troca de faixa e nao mexe no grupo que ja e da faixa`() {
        abrir(TipoLancamento.SAIDA, "g-div")
        tocar(FaixaRegra.NECESSIDADES)
        tocar(FaixaRegra.DESEJOS)
        assertEquals(listOf(Dados.desejos.id), escolhidos)
        compose.onNodeWithTag(TagsFormulario.faixa(FaixaRegra.FUTURO)).assertDoesNotExist()
    }

    @Test
    fun `entrada nao mostra os atalhos`() {
        abrir(TipoLancamento.ENTRADA, Dados.necessidades.id)
        compose.onNodeWithTag(TagsFormulario.faixa(FaixaRegra.DESEJOS)).assertDoesNotExist()
    }
}
