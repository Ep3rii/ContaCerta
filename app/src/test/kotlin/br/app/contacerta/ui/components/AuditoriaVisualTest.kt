package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import br.app.contacerta.domain.calc.ResultadoFaixa
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.lancamentos.ItemLancamento
import br.app.contacerta.ui.lancamentos.TipoItem
import br.app.contacerta.ui.theme.ContaCertaTheme
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertTrue

/** Correções da terceira auditoria visual (spec 018). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class AuditoriaVisualTest {
    @get:Rule
    val compose = createComposeRule()

    private fun mostrar(
        escala: Float,
        conteudo: @Composable () -> Unit,
    ) = compose.setContent {
        ContaCertaTheme {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale = escala)) { conteudo() }
        }
    }

    @Test
    fun `faixa acima da meta avisa o leitor de tela pelo icone`() {
        mostrar(1f) { LinhaFaixa(ResultadoFaixa(FaixaRegra.NECESSIDADES, Money(52_000), 50, false), Money(100_000)) }
        compose.onNodeWithContentDescription("acima da meta", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `com a fonte em 200 por cento Mudar fica abaixo do nome da faixa`() {
        mostrar(2f) { LinhaFaixaEscolhida("Necessidades", {}) }
        val nome = compose.onNodeWithText("Necessidades").getUnclippedBoundsInRoot()
        val mudar = compose.onNodeWithText("Mudar").getUnclippedBoundsInRoot()
        assertTrue(mudar.top >= nome.bottom)
    }

    @Test
    fun `com a fonte em 200 por cento o valor do lancamento fica abaixo da descricao`() {
        val item = ItemLancamento("1", LocalDate(2026, 3, 10), "Supermercado", "Alimentação", Money(15_290), TipoItem.SAIDA, false)
        mostrar(2f) { LinhaTransacao(item) {} }
        val descricao = compose.onNodeWithText("Supermercado", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val valor = compose.onNodeWithText("R$ 152,90", substring = true, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(valor.top >= descricao.bottom, "valor=$valor descricao=$descricao")
    }

    @Test
    fun `rotulos lado a lado usam um tamanho so que cresce no maximo 1,3x`() {
        var normal = TextUnit.Unspecified
        var estreito = TextUnit.Unspecified
        mostrar(2f) {
            Column {
                val estilo = MaterialTheme.typography.labelSmall
                normal = tamanhoComum(listOf("Início", "Relatórios"), 200.dp, estilo, 1.3f)
                estreito = tamanhoComum(listOf("Início", "Relatórios"), 40.dp, estilo, 1.3f)
            }
        }
        compose.waitForIdle()
        // Em sp, a escala 2x do sistema ainda se aplica: 11sp × 1,3 / 2 = 7,15sp.
        assertTrue(normal.value <= 11f * 1.3f / 2f + 0.01f, "normal=$normal estreito=$estreito")
        assertTrue(estreito.value < normal.value, "normal=$normal estreito=$estreito")
    }
}
