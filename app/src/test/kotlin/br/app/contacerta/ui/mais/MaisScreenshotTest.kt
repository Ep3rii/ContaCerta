package br.app.contacerta.ui.mais

import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Spec 005, C5: tela "Mais" em cartões, no tema escuro. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MaisScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun mais() {
        compose.setContent { ContaCertaTheme(escuro = true) { Surface { MaisScreen(AcoesMais()) {} } } }
        compose.onRoot().captureRoboImage("src/test/screenshots/mais_escuro.png")
    }
}
