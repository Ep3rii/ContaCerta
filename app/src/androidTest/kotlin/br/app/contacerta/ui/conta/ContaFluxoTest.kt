package br.app.contacerta.ui.conta

import android.util.Log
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
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import br.app.contacerta.MainActivity
import br.app.contacerta.di.TesteNuvemModule
import br.app.contacerta.ui.fecharTeclado
import br.app.contacerta.ui.mais.TagsMais
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** T136 — login por código, indicador, "Sincronizar agora" e saída (US7-1, US7-2, US7-6) com nuvem falsa. */
@HiltAndroidTest
class ContaFluxoTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val espera = 10_000L

    @Before
    fun setUp() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        WorkManagerTestInitHelper.initializeTestWorkManager(
            contexto,
            Configuration.Builder().setMinimumLoggingLevel(Log.DEBUG).setExecutor(SynchronousExecutor()).build(),
        )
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

    private fun abrirConta() {
        compose.onNode(hasText("Mais") and hasClickAction()).performClick()
        esperarTag(TagsMais.CONTA)
        compose.onNodeWithTag(TagsMais.CONTA).performScrollTo().performClick()
    }

    private fun entrar(codigo: String = TesteNuvemModule.CODIGO_TESTE) {
        esperarTag(TagsConta.ENTRAR)
        compose.onNodeWithTag(TagsConta.ENTRAR).performClick()
        esperarTag(TagsEntrar.EMAIL)
        compose.onNodeWithTag(TagsEntrar.EMAIL).performTextInput("pessoa@example.com")
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsEntrar.ENVIAR).performClick()
        esperarTag(TagsEntrar.CODIGO)
        compose.onNodeWithTag(TagsEntrar.CODIGO).performTextInput(codigo)
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsEntrar.CONFIRMAR).performClick()
    }

    @Test
    fun codigoErradoMostraErroECertoEntraESincroniza() {
        abrirConta()
        entrar("000000")
        esperarTag(TagsEntrar.ERRO)
        compose.onNodeWithText("Código errado ou expirado", substring = true).assertExists()
        // O reenvio só libera depois de 60 s.
        compose.onNodeWithText("Reenviar em", substring = true).assertExists()

        compose.onNodeWithTag(TagsEntrar.CODIGO).performTextClearance()
        compose.onNodeWithTag(TagsEntrar.CODIGO).performTextInput(TesteNuvemModule.CODIGO_TESTE)
        compose.fecharTeclado()
        compose.onNodeWithTag(TagsEntrar.CONFIRMAR).performClick()

        // US7-1: dados locais sobem no primeiro ciclo; o indicador mostra "Sincronizado" com data/hora.
        esperarTexto("Conectado como pessoa@example.com")
        compose.waitUntil(espera) { compose.onAllNodesWithText("Sincronizado").fetchSemanticsNodes().isNotEmpty() }
        esperarTexto("Última sincronização:")
        compose.onNodeWithTag(TagsConta.SINCRONIZAR).performClick()
    }

    @Test
    fun sairMantendoDadosContinuaComOsDadosLocais() {
        abrirConta()
        entrar()
        esperarTag(TagsConta.SAIR)
        compose.onNodeWithTag(TagsConta.SAIR).performClick()
        esperarTag(TagsConta.SAIR_MANTER)
        compose.onNodeWithTag(TagsConta.SAIR_MANTER).performClick()

        esperarTag(TagsConta.ENTRAR)
        compose.onNodeWithContentDescription("Voltar").performClick()
        esperarTag(TagsMais.CONTA)
        compose.onNode(hasText("Contas") and hasClickAction()).performClick()
        esperarTexto("Banco do Brasil")
    }

    @Test
    fun sairApagandoDadosVoltaParaAPrimeiraAbertura() {
        abrirConta()
        entrar()
        esperarTag(TagsConta.SAIR)
        compose.onNodeWithTag(TagsConta.SAIR).performClick()
        esperarTag(TagsConta.SAIR_APAGAR)
        compose.onNodeWithTag(TagsConta.SAIR_APAGAR).performClick()
        esperarTag(TagsConta.APAGAR_CONFIRMAR)
        compose.onNodeWithTag(TagsConta.APAGAR_CONFIRMAR).performClick()

        esperarTexto("Usar lista sugerida")
    }
}
