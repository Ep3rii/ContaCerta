package br.app.contacerta.ui.conta

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import br.app.contacerta.data.db.entity.SyncLogEntity
import br.app.contacerta.data.sync.ErroAuth
import br.app.contacerta.data.sync.SessaoNuvem
import br.app.contacerta.data.sync.StatusSync
import br.app.contacerta.data.sync.SyncEngine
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

/** T146 — screenshots do login e dos estados de sincronização. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ContaScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun fuso() = TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))

    private fun capturar(
        nome: String,
        escuro: Boolean = false,
        conteudo: @Composable () -> Unit,
    ) {
        compose.setContent { ContaCertaTheme(escuro = escuro) { Surface { conteudo() } } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$nome.png", roborazziOptions = OPCOES)
    }

    // 10/03/2026 14:30 em São Paulo.
    private val instante = 1_773_163_800_000L
    private val conectado = SessaoNuvem.Conectado("u1", "pessoa@example.com")

    private fun conta(
        status: StatusSync,
        sessao: SessaoNuvem = conectado,
    ) = ContaUiState(nuvemDisponivel = true, sessao = sessao, status = status)

    private fun log(vararg itens: Pair<String, String?>) =
        itens.mapIndexed { i, (resultado, codigo) -> SyncLogEntity(i.toLong(), instante - i * 60_000L, resultado, codigo) }

    @Composable
    private fun Tela(estado: ContaUiState) = ContaSincronizacaoConteudo(estado, {}, {}, {}, {})

    @Test
    fun entrarEmail() =
        capturar("entrar_email") {
            EntrarConteudo(EntrarUiState(email = "pessoa@example.com"), {}, {}, {}, {}, {}, {}, {})
        }

    @Test
    fun entrarCodigoComErro() =
        capturar("entrar_codigo_erro") {
            EntrarConteudo(
                EntrarUiState(EtapaEntrar.CODIGO, "pessoa@example.com", "000000", erro = ErroAuth.CODIGO_INVALIDO, segundosReenvio = 42),
                {},
                {},
                {},
                {},
                {},
                {},
                {},
            )
        }

    @Test
    fun desconectado() = capturar("conta_desconectado") { Tela(conta(StatusSync(false, 0, emptyList()), SessaoNuvem.Desconectado)) }

    @Test
    fun sincronizado() = capturar("conta_sincronizado") { Tela(conta(StatusSync(false, 0, log("SUCESSO" to null)))) }

    @Test
    fun sincronizadoEscuro() =
        capturar("conta_sincronizado_escuro", escuro = true) { Tela(conta(StatusSync(false, 0, log("SUCESSO" to null)))) }

    @Test
    fun sincronizando() = capturar("conta_sincronizando") { Tela(conta(StatusSync(true, 3, log("SUCESSO" to null)))) }

    @Test
    fun pendente() =
        capturar("conta_pendente") {
            Tela(conta(StatusSync(false, 3, log("ERRO" to SyncEngine.CODIGO_SEM_REDE, "SUCESSO" to null))))
        }

    @Test
    fun erroSessao() =
        capturar("conta_erro_sessao") {
            Tela(conta(StatusSync(false, 0, log("ERRO" to SyncEngine.CODIGO_SESSAO, "ERRO" to "HTTP_500", "SUCESSO" to null))))
        }
}
