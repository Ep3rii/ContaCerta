package br.app.contacerta.ui.contas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.ui.theme.ContaCertaTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Reordenar contas (data-model `Conta.ordem`): setas, arrastar e cancelar. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ReordenarContasTest {
    @get:Rule
    val compose = createComposeRule()

    private var gravada: List<Id>? = null
    private var cancelou = false

    @Before
    fun setUp() {
        val contas = listOf("a", "b", "c", "d").map { Conta(it, "Conta $it", TipoConta.CORRENTE, cor = 0, icone = "banco") }
        compose.setContent { ContaCertaTheme { ReordenarContas(contas, { gravada = it }, { cancelou = true }) } }
    }

    /** Arrasta pela alça em passos curtos, com um quadro entre eles, como um dedo de verdade. */
    private fun arrastar(
        id: Id,
        linhas: Float,
    ) {
        val alca = compose.onNodeWithTag(TagsReordenar.alca(id))
        alca.performTouchInput { down(center) }
        repeat(PASSOS) {
            // Cada linha tem 56dp: 48 do botão e 8 de margem.
            alca.performTouchInput { moveBy(Offset(0f, 56.dp.toPx() * linhas / PASSOS)) }
            compose.waitForIdle()
        }
        alca.performTouchInput { up() }
    }

    @Test
    fun setasMudamAOrdemSoGravadaAoConcluir() {
        compose.onNodeWithTag(TagsReordenar.subir("a")).assertIsNotEnabled()
        compose.onNodeWithTag(TagsReordenar.descer("d")).assertIsNotEnabled()
        compose.onNodeWithTag(TagsReordenar.descer("a")).performClick()
        compose.onNodeWithTag(TagsReordenar.subir("d")).performClick()
        assertNull(gravada)
        compose.onNodeWithTag(TagsReordenar.CONCLUIR).performClick()
        assertEquals(listOf("b", "a", "d", "c"), gravada)
    }

    @Test
    fun arrastarParaBaixoLevaAContaAoFim() {
        arrastar("a", linhas = 3.4f)
        compose.onNodeWithTag(TagsReordenar.CONCLUIR).performClick()
        assertEquals(listOf("b", "c", "d", "a"), gravada)
    }

    @Test
    fun arrastarParaCimaLevaAContaAoInicio() {
        arrastar("c", linhas = -2.4f)
        compose.onNodeWithTag(TagsReordenar.CONCLUIR).performClick()
        assertEquals(listOf("c", "a", "b", "d"), gravada)
    }

    @Test
    fun cancelarNaoGrava() {
        compose.onNodeWithTag(TagsReordenar.descer("a")).performClick()
        compose.onNodeWithTag(TagsReordenar.CANCELAR).performClick()
        assertTrue(cancelou)
        assertNull(gravada)
    }

    private companion object {
        const val PASSOS = 40
    }
}
