package br.app.contacerta.ui.seguranca

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import br.app.contacerta.MainActivity
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.di.AutenticadorFalso
import br.app.contacerta.di.TesteNuvemModule
import br.app.contacerta.seguranca.TAG_DESBLOQUEAR
import br.app.contacerta.ui.conta.TagsConta
import br.app.contacerta.ui.conta.TagsEntrar
import br.app.contacerta.ui.fecharTeclado
import br.app.contacerta.ui.mais.TagsMais
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File
import javax.inject.Inject

/**
 * T152 — Segurança de ponta a ponta (US8-1, US8-2, US8-3 geração, US8-4, US8-6) com autenticador e nuvem falsos.
 * A gravação e a leitura do arquivo pelo seletor do Android ficam no `BackupRestauracaoTest` (JVM).
 */
@HiltAndroidTest
class SegurancaFluxoTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val espera = 10_000L

    @Inject lateinit var writer: BackupWriter

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            InstrumentationRegistry.getInstrumentation().targetContext,
            Configuration.Builder().setMinimumLoggingLevel(Log.DEBUG).setExecutor(SynchronousExecutor()).build(),
        )
        AutenticadorFalso.aprovar = true
        AutenticadorFalso.pedidos = 0
        hilt.inject()
        esperarTexto("Usar lista sugerida")
        compose.onNodeWithText("Usar lista sugerida").performClick()
        esperarTexto("Mais")
    }

    private fun esperarTexto(texto: String) {
        compose.waitUntil(espera) { compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun esperarTag(tag: String) {
        compose.waitUntil(espera) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun abrirMais(tag: String) {
        compose.onNode(hasText("Mais") and hasClickAction()).performClick()
        esperarTag(tag)
        compose.onNodeWithTag(tag).performScrollTo().performClick()
    }

    @Test
    fun bloqueioImediatoExigeAutenticacaoAoVoltar() {
        abrirMais(TagsMais.SEGURANCA)
        esperarTag(TagsSeguranca.BLOQUEIO)
        compose.onNodeWithTag(TagsSeguranca.BLOQUEIO).performClick()
        esperarTag(TagsSeguranca.TEMPO)
        compose.onNodeWithTag(TagsSeguranca.TEMPO).performClick()
        compose.onNodeWithTag("${TagsSeguranca.TEMPO}:0").performClick()
        compose.waitForIdle()

        // Vai para o segundo plano e volta: com "Imediatamente", a tela de bloqueio aparece.
        AutenticadorFalso.aprovar = false
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        Thread.sleep(PROCESSO_PARA_MS) // o ProcessLifecycleOwner espera ~700 ms antes do ON_STOP
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        esperarTag(TAG_DESBLOQUEAR)
        compose.onNodeWithText("ContaCerta bloqueado").assertExists()

        AutenticadorFalso.aprovar = true
        compose.onNodeWithTag(TAG_DESBLOQUEAR).performClick()
        esperarTag(TagsSeguranca.BLOQUEIO)
    }

    @Test
    fun ocultarValoresMascaraAteTocar() {
        abrirMais(TagsMais.SEGURANCA)
        esperarTag(TagsSeguranca.OCULTAR)
        compose.onNodeWithTag(TagsSeguranca.OCULTAR).performClick()
        compose.onNodeWithContentDescription("Voltar").performClick()
        esperarTag(TagsMais.SEGURANCA)
        compose.onNode(hasText("Contas") and hasClickAction()).performClick()
        esperarTexto("R$ ••••")
    }

    @Test
    fun gerarBackupValidaASenha() {
        abrirMais(TagsMais.SEGURANCA)
        esperarTag(TagsSeguranca.GERAR)
        compose.onNodeWithTag(TagsSeguranca.GERAR).performClick()
        esperarTag(TagsBackup.SENHA)
        compose.onNodeWithTag(TagsBackup.ESCOLHER_LOCAL).assertIsNotEnabled()
        compose.onNodeWithTag(TagsBackup.SENHA).performTextInput("curta")
        compose.onNodeWithTag(TagsBackup.ESCOLHER_LOCAL).assertIsNotEnabled()
        compose.onNodeWithTag(TagsBackup.SENHA).performTextInput("-mas-agora-longa")
        compose.onNodeWithTag(TagsBackup.SENHA_CONFIRMAR).performTextInput("curta-mas-agora-longa")
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsBackup.ESCOLHER_LOCAL).assertIsEnabled()
        // Sem senha: aviso de dados sem proteção.
        compose.onNodeWithTag(TagsBackup.SEM_SENHA).performClick()
        compose.onNodeWithText("sem proteção", substring = true).assertExists()
        compose.onNodeWithTag(TagsBackup.ESCOLHER_LOCAL).assertIsEnabled()
    }

    @Test
    fun apagarDadosDesteAparelhoComDuplaConfirmacao() {
        abrirMais(TagsMais.SEGURANCA)
        esperarTag(TagsSeguranca.APAGAR)
        compose.onNodeWithTag(TagsSeguranca.APAGAR).performScrollTo().performClick()
        esperarTag(TagsApagar.CONTINUAR)
        compose.onNodeWithTag(TagsApagar.CONTINUAR).performClick()
        esperarTag(TagsApagar.CONFIRMAR)
        compose.onNodeWithTag(TagsApagar.CONFIRMAR).performClick()
        esperarTexto("Usar lista sugerida")
    }

    @Test
    fun excluirContaComDuplaConfirmacaoVoltaParaAPrimeiraAbertura() {
        abrirMais(TagsMais.CONTA)
        esperarTag(TagsConta.ENTRAR)
        compose.onNodeWithTag(TagsConta.ENTRAR).performClick()
        esperarTag(TagsEntrar.EMAIL)
        compose.onNodeWithTag(TagsEntrar.EMAIL).performTextInput("pessoa@example.com")
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsEntrar.ENVIAR).performClick()
        esperarTag(TagsEntrar.CODIGO)
        compose.onNodeWithTag(TagsEntrar.CODIGO).performTextInput(TesteNuvemModule.CODIGO_TESTE)
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsEntrar.CONFIRMAR).performClick()

        esperarTag(TagsConta.EXCLUIR)
        compose.onNodeWithTag(TagsConta.EXCLUIR).performScrollTo().performClick()
        esperarTag(TagsApagar.CONTINUAR)
        compose.onNodeWithTag(TagsApagar.CONTINUAR).performClick()
        esperarTag(TagsApagar.CONFIRMAR)
        compose.onNodeWithTag(TagsApagar.CONFIRMAR).performClick()
        esperarTexto("Usar lista sugerida")
    }

    @Test
    fun restaurarBackupProtegidoPedeSenhaEMescla() {
        // Backup do próprio aparelho (lista sugerida) gravado num arquivo, como se viesse do Drive.
        val arquivo = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "teste.contacerta")
        runBlocking { arquivo.outputStream().use { writer.gerar(it, "senha-forte".toCharArray()) } }
        Intents.init()
        try {
            intending(hasAction(Intent.ACTION_OPEN_DOCUMENT))
                .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(arquivo))))
            abrirMais(TagsMais.SEGURANCA)
            esperarTag(TagsSeguranca.RESTAURAR)
            compose.onNodeWithTag(TagsSeguranca.RESTAURAR).performScrollTo().performClick()

            esperarTagComTolerancia(TagsBackup.RESTAURAR_SENHA)
            compose.onNodeWithTag(TagsBackup.RESTAURAR_SENHA).performTextInput("senha-errada")
            compose.onNodeWithTag(TagsBackup.RESTAURAR_OK).performSemanticsAction(SemanticsActions.OnClick)
            // Derivar a chave (600 mil iterações) é lento de propósito, e o emulador do CI varia muito.
            compose.waitUntil(ESPERA_DECIFRAR_MS) {
                compose.onAllNodesWithText("Senha incorreta", substring = true).fetchSemanticsNodes().isNotEmpty()
            }

            compose.onNodeWithTag(TagsBackup.RESTAURAR_SENHA).performTextClearance()
            compose.onNodeWithTag(TagsBackup.RESTAURAR_SENHA).performTextInput("senha-forte")
            compose.onNodeWithTag(TagsBackup.RESTAURAR_OK).performSemanticsAction(SemanticsActions.OnClick)
            // O aparelho já tem dados: escolher o modo.
            compose.waitUntil(ESPERA_DECIFRAR_MS) { compose.onAllNodesWithTag(TagsBackup.MESCLAR).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag(TagsBackup.MESCLAR).performClick()
            esperarTag(TagsBackup.RESULTADO)
            compose.onNodeWithText("Backup restaurado", substring = true).assertExists()
        } finally {
            Intents.release()
        }
    }

    /** Ao voltar do seletor simulado, a árvore do Compose some por um instante; a espera tenta de novo. */
    private fun esperarTagComTolerancia(tag: String) {
        compose.waitUntil(espera) { runCatching { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false) }
    }

    private companion object {
        const val PROCESSO_PARA_MS = 1_500L
        const val ESPERA_DECIFRAR_MS = 60_000L
    }
}
