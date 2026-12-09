package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.app.contacerta.ui.lancamentos.OPCOES
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tela de abertura (spec 006, FR-010). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AberturaTest {
    @get:Rule
    val compose = createComposeRule()

    /** Avança o relógio quadro a quadro, como na tela de verdade. */
    private fun avancar(ms: Long) {
        repeat((ms / QUADRO_MS).toInt()) {
            compose.mainClock.advanceTimeBy(QUADRO_MS)
            compose.waitForIdle()
        }
    }

    private companion object {
        const val QUADRO_MS = 16L
    }

    @Test
    fun `termina em menos de 1 segundo depois que o app esta pronto`() {
        var concluida = false
        compose.mainClock.autoAdvance = false
        compose.setContent { ContaCertaTheme { Abertura(pronto = true) { concluida = true } } }
        avancar(1_000)
        assertTrue(concluida)
    }

    @Test
    fun `espera o app ficar pronto`() {
        var concluida = false
        var pronto by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent { ContaCertaTheme { Abertura(pronto) { concluida = true } } }
        avancar(2_000)
        assertFalse(concluida)
        pronto = true
        avancar(400)
        assertEquals(true, concluida)
    }

    @Test
    fun logoSeDesenhando() {
        compose.setContent {
            ContaCertaTheme {
                Surface {
                    Row {
                        listOf(0.3f, 0.6f, 0.8f, 1f).forEach { LogoContaCerta(Modifier.size(80.dp), it) }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/abertura_logo.png", roborazziOptions = OPCOES)
    }

    @Test
    fun abertura() {
        compose.mainClock.autoAdvance = false
        compose.setContent { ContaCertaTheme { Abertura(pronto = false) {} } }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onRoot().captureRoboImage("src/test/screenshots/abertura.png", roborazziOptions = OPCOES)
    }
}
