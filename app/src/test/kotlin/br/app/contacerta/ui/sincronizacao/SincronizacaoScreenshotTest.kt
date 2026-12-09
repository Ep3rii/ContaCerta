package br.app.contacerta.ui.sincronizacao

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import br.app.contacerta.data.arquivonuvem.ErroVinculo
import br.app.contacerta.data.arquivonuvem.VinculoNuvem
import br.app.contacerta.ui.lancamentos.OPCOES
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.TimeZone

/** Screenshots da sincronização por arquivo (spec 002). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SincronizacaoScreenshotTest {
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

    @Before
    fun fuso() = TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))

    // 10/03/2026 14:30 em São Paulo.
    private val vinculo =
        VinculoNuvem("content://x", "contacerta-sincronizacao.contacerta", "Google Drive", "", "", 1, 1_773_163_800_000L)

    private fun tela(
        nome: String,
        estado: SincronizacaoUiState,
    ) = capturar(nome) { SincronizacaoConteudo(estado, AcoesSincronizacao()) }

    @Test
    fun desligada() = tela("sync_desligada", SincronizacaoUiState(carregando = false))

    @Test
    fun ligada() = tela("sync_ligada", SincronizacaoUiState(carregando = false, vinculo = vinculo))

    @Test
    fun arquivoEstranho() =
        tela("sync_arquivo_estranho", SincronizacaoUiState(carregando = false, falha = ErroSincronizacao.NAO_RECONHECIDO))

    @Test
    fun erro() = tela("sync_erro", SincronizacaoUiState(carregando = false, vinculo = vinculo, falha = ErroSincronizacao.GRAVACAO))

    @Test
    fun exclusaoEmMassa() =
        tela(
            "sync_exclusao_em_massa",
            SincronizacaoUiState(carregando = false, vinculo = vinculo.copy(erro = ErroVinculo.EXCLUSAO_EM_MASSA, exclusoes = 42)),
        )

    @Test
    fun semAcesso() =
        tela("sync_sem_acesso", SincronizacaoUiState(carregando = false, vinculo = vinculo.copy(erro = ErroVinculo.SEM_ACESSO)))
}
