package br.app.contacerta.ui.importar

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.platform.app.InstrumentationRegistry
import br.app.contacerta.MainActivity
import br.app.contacerta.domain.exportacao.LinhaExportacao
import br.app.contacerta.ui.abrirLancamentos
import br.app.contacerta.ui.abrirMais
import br.app.contacerta.ui.esperarInicio
import br.app.contacerta.ui.lancamentos.TagsExportar
import br.app.contacerta.ui.mais.TagsMais
import br.app.contacerta.ui.usarListaSugerida
import br.app.contacerta.ui.verTodoOPeriodo
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File

/** T092 — importação e exportação de ponta a ponta (US4-1 a US4-9), com o seletor de arquivos simulado. */
@HiltAndroidTest
class ImportarFluxoTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val espera = 10_000L
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        hilt.inject()
        Intents.init()
        compose.waitUntil(espera) { compose.onAllNodesWithText("Usar lista sugerida").fetchSemanticsNodes().isNotEmpty() }
        compose.usarListaSugerida()
        compose.esperarInicio()
    }

    @After
    fun tearDown() = Intents.release()

    /** Copia a fixture dos assets de teste para o cache e faz o seletor de arquivos devolvê-la. */
    private fun escolherNoSeletor(asset: String) {
        val arquivo = File(contexto.cacheDir, asset)
        InstrumentationRegistry.getInstrumentation().context.assets.open(asset).use { e -> arquivo.outputStream().use { e.copyTo(it) } }
        intending(hasAction(Intent.ACTION_OPEN_DOCUMENT))
            .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(arquivo))))
    }

    private fun abrirImportacao() {
        compose.abrirMais()
        compose.onNodeWithTag(TagsMais.IMPORTAR).performScrollTo().performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsImportar.ESCOLHER).fetchSemanticsNodes().isNotEmpty() }
    }

    /**
     * Espera o texto aparecer. Ao voltar do seletor de arquivos simulado, a activity pausa por um instante e a
     * árvore do Compose some; nesse intervalo a busca lança exceção, e a espera simplesmente tenta de novo.
     */
    private fun esperarTexto(texto: String) {
        compose.waitUntil(espera) {
            runCatching { compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)
        }
    }

    private fun voltar() {
        compose.onNodeWithContentDescription("Voltar").performClick()
    }

    @Test
    fun importarResumoDesfazerEReimportar() {
        escolherNoSeletor("importacao-ponto-e-virgula.csv")
        abrirImportacao()
        compose.onNodeWithTag(TagsImportar.ESCOLHER).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsImportar.RESUMO).fetchSemanticsNodes().isNotEmpty() }
        // Resumo antes de gravar (US4-1, US4-4, US4-6, FR-023).
        esperarTexto("Resumo de \"importacao-ponto-e-virgula.csv\"")
        // Contas e categorias já existem na lista sugerida e são reaproveitadas; as subcategorias são novas.
        compose.onNodeWithText("Abas lidas: importacao-ponto-e-virgula", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Subcategorias que serão criadas: Salário, Mercado", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(TagsImportar.CONFIRMAR).performScrollTo().performClick()
        esperarTexto("9 lançamentos importados")

        // A lista mostra o que foi importado.
        voltar()
        compose.abrirLancamentos()
        // Os lançamentos do arquivo são de março de 2026; o app abre no mês atual.
        compose.verTodoOPeriodo()
        esperarTexto("9 encontrados")

        // Reimportar com lançamentos existentes: pergunta o modo; acrescentar não duplica (US4-5).
        abrirImportacao()
        compose.onNodeWithTag(TagsImportar.ESCOLHER).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsImportar.ACRESCENTAR).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(TagsImportar.ACRESCENTAR).performClick()
        esperarTexto("Nenhum lançamento novo para importar.")
        compose.onNodeWithTag(TagsImportar.CONFIRMAR).performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag(TagsImportar.CANCELAR).performScrollTo().performClick()

        // Desfazer a última importação, com confirmação (US4-9).
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsImportar.DESFAZER).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(TagsImportar.DESFAZER).performClick()
        compose.onNode(hasText("Desfazer última importação") and hasAnyAncestor(isDialog())).performClick()
        esperarTexto("Importação desfeita")
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsImportar.DESFAZER).fetchSemanticsNodes().isEmpty() }
        voltar()
        compose.abrirLancamentos()
        esperarTexto("Nenhum lançamento ainda")
    }

    @Test
    fun substituirPedeConfirmacao() {
        escolherNoSeletor("importacao-excel.xlsx")
        abrirImportacao()
        compose.onNodeWithTag(TagsImportar.ESCOLHER).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsImportar.CONFIRMAR).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(TagsImportar.CONFIRMAR).performScrollTo().performClick()
        // A aba "Resumo" tem o cabeçalho na linha 3 e, desde a spec 009, também é lida.
        esperarTexto("12 lançamentos importados")
        compose.onNodeWithText("Importar outro arquivo").performClick()
        compose.onNodeWithTag(TagsImportar.ESCOLHER).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsImportar.SUBSTITUIR).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(TagsImportar.SUBSTITUIR).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsImportar.CONFIRMAR).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(TagsImportar.CONFIRMAR).performScrollTo().performClick()
        compose.onNodeWithText("Substituir tudo?").assertIsDisplayed()
        compose.onNode(hasText("Substituir tudo") and hasAnyAncestor(isDialog())).performClick()
        esperarTexto("13 lançamentos importados")
        // "Substituir tudo" não pode ser desfeita (FR-023a).
        assertTrue(compose.onAllNodesWithTag(TagsImportar.DESFAZER).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun arquivoCorrompidoMostraOFormatoEsperado() {
        escolherNoSeletor("importacao-corrompido.xlsx")
        abrirImportacao()
        compose.onNodeWithTag(TagsImportar.ESCOLHER).performClick()
        esperarTexto("Não foi possível ler este arquivo")
        compose.onNodeWithText("Nada foi alterado", substring = true).assertIsDisplayed()
    }

    @Test
    fun exportarCsvSalvaAListaAtual() {
        escolherNoSeletor("importacao-ponto-e-virgula.csv")
        abrirImportacao()
        compose.onNodeWithTag(TagsImportar.ESCOLHER).performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsImportar.CONFIRMAR).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(TagsImportar.CONFIRMAR).performScrollTo().performClick()
        esperarTexto("9 lançamentos importados")
        voltar()
        compose.abrirLancamentos()
        // Os lançamentos do arquivo são de março de 2026; o app abre no mês atual.
        compose.verTodoOPeriodo()
        esperarTexto("9 encontrados")

        val destino = File(contexto.cacheDir, "exportado.csv").apply { delete() }
        intending(hasAction(Intent.ACTION_CREATE_DOCUMENT))
            .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(destino))))
        compose.onNodeWithTag(TagsExportar.MENU).performClick()
        compose.onNodeWithTag(TagsExportar.CSV).performClick()
        compose.onNodeWithTag(TagsExportar.SALVAR).performClick()
        esperarTexto("lançamentos exportados")
        val linhas = destino.readText(Charsets.UTF_8).removePrefix("\uFEFF").trimEnd().split("\r\n")
        assertEquals(
            LinhaExportacao.CABECALHO.joinToString(";"),
            linhas.first(),
        )
        // 9 lançamentos; as duas linhas de transferência importadas não formam par do app, então saem como estão.
        assertEquals(10, linhas.size)
    }

    @Test
    fun exportarPeloMaisAbreOMenuDaLista() {
        compose.abrirMais()
        compose.onNodeWithTag(TagsMais.EXPORTAR).performScrollTo().performClick()
        compose.waitUntil(espera) { compose.onAllNodesWithTag(TagsExportar.CSV).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(TagsExportar.XLSX).assertExists()
    }
}
