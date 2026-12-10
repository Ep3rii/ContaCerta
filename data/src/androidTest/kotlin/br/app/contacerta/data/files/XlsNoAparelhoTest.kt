package br.app.contacerta.data.files

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * O Apache POI é compilado para Java 17; no aparelho, algum método novo do Java pode faltar no Android 8 (API 26).
 * Lê um .xls de verdade no aparelho para provar que a leitura funciona da versão mínima até a atual.
 */
@RunWith(AndroidJUnit4::class)
class XlsNoAparelhoTest {
    @Test
    fun le_xls_do_excel_no_aparelho() =
        runTest {
            val contexto = InstrumentationRegistry.getInstrumentation()
            val arquivo = File(contexto.targetContext.cacheDir, FIXTURE)
            contexto.context.assets.open(FIXTURE).use { entrada -> arquivo.outputStream().use { entrada.copyTo(it) } }

            LeitorPlanilha.abrir(arquivo, FIXTURE).use { planilha ->
                assertEquals(listOf("Lançamentos", "Carteira", "Resumo", "Vazia"), planilha.abas.map { it.nome })
                assertTrue(lerPlanilha(planilha).validas > 0, "nenhuma linha válida lida do .xls")
            }
        }

    private companion object {
        const val FIXTURE = "importacao-excel.xls"
    }
}
