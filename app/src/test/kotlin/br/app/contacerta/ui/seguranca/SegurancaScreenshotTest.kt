package br.app.contacerta.ui.seguranca

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.seguranca.TelaBloqueio
import br.app.contacerta.ui.lancamentos.OPCOES
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** T163 — screenshots da tela de Segurança e da tela de bloqueio. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SegurancaScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun capturar(
        nome: String,
        escuro: Boolean = false,
        conteudo: @Composable () -> Unit,
    ) {
        compose.setContent { ContaCertaTheme(escuro = escuro) { Surface { conteudo() } } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$nome.png", roborazziOptions = OPCOES)
    }

    private val comBloqueio = SegurancaUiState(Preferencias(bloqueioAtivo = true, ocultarValores = true), autenticacaoDisponivel = true)

    @Test
    fun seguranca() = capturar("seguranca") { SegurancaConteudo(comBloqueio, AcoesSeguranca()) }

    @Test
    fun segurancaEscuro() = capturar("seguranca_escuro", escuro = true) { SegurancaConteudo(comBloqueio, AcoesSeguranca()) }

    @Test
    fun segurancaSemBloqueioDeTela() =
        capturar("seguranca_sem_bloqueio_tela") { SegurancaConteudo(SegurancaUiState(Preferencias(), false), AcoesSeguranca()) }

    @Test
    fun telaBloqueio() = capturar("tela_bloqueio") { TelaBloqueio {} }
}
