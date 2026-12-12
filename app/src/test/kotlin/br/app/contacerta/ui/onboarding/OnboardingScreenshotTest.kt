package br.app.contacerta.ui.onboarding

import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import br.app.contacerta.ui.lancamentos.OPCOES
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Primeira abertura (spec 008) no celular, no tema escuro e com a fonte ampliada. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class OnboardingScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun capturar(
        nome: String,
        escuro: Boolean = false,
        fonte: Float = 1f,
        bancos: Set<String>? = null,
    ) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, fonte)) {
                ContaCertaTheme(escuro = escuro) {
                    Surface { OnboardingConteudo(processando = false, onListaSugerida = {}, onVazio = {}, bancos = bancos) }
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$nome.png", roborazziOptions = OPCOES)
    }

    @Test
    fun primeiraAbertura() = capturar("primeira_abertura")

    @Test
    fun primeiraAberturaEscura() = capturar("primeira_abertura_escuro", escuro = true)

    @Test
    @Config(qualifiers = "w360dp-h1600dp-xxhdpi")
    fun primeiraAberturaFonteAmpliada() = capturar("primeira_abertura_fonte_200", fonte = 2f)

    /** Segunda etapa da lista sugerida (spec 016), com dois bancos marcados. */
    @Test
    @Config(qualifiers = "w411dp-h1100dp-xxhdpi")
    fun escolhaDosBancos() = capturar("primeira_abertura_bancos", bancos = setOf("Nubank", "Inter"))

    @Test
    @Config(qualifiers = "w411dp-h1100dp-xxhdpi")
    fun escolhaDosBancosEscura() = capturar("primeira_abertura_bancos_escuro", escuro = true, bancos = setOf("Nubank", "Inter"))
}
