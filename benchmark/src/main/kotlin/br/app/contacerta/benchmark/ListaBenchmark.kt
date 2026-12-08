package br.app.contacerta.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * SC-005 com 10.000 lançamentos: rolagem da lista sem travamentos e filtro pela busca (meta < 300 ms,
 * lida no `frameDurationCpuMs` e no tempo até a lista se atualizar).
 */
@RunWith(AndroidJUnit4::class)
class ListaBenchmark {
    @get:Rule
    val regra = MacrobenchmarkRule()

    private fun medir(acao: androidx.benchmark.macro.MacrobenchmarkScope.() -> Unit) =
        regra.measureRepeated(
            packageName = PACOTE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.Partial(),
            startupMode = StartupMode.WARM,
            iterations = ITERACOES,
            setupBlock = {
                if (iteration == 0) semear10Mil()
                startActivityAndWait()
                abrirAba("Ver todas")
            },
            measureBlock = acao,
        )

    /** Rolagem rápida da lista com 10.000 lançamentos (quadros perdidos e duração dos quadros). */
    @Test
    fun rolarListaCom10Mil(): Unit =
        medir {
            val lista = device.wait(Until.findObject(By.scrollable(true)), ESPERA_MS)
            repeat(ROLAGENS) {
                lista?.fling(Direction.DOWN)
                device.waitForIdle()
            }
        }

    /** Busca por "mercado" e limpeza da busca com 10.000 lançamentos. */
    @Test
    fun filtrarPelaBuscaCom10Mil(): Unit =
        medir {
            val busca = device.wait(Until.findObject(By.clazz("android.widget.EditText")), ESPERA_MS)
            busca?.text = "mercado"
            device.wait(Until.hasObject(By.textContains("Mercado")), ESPERA_MS)
            busca?.text = ""
            device.waitForIdle()
        }

    private companion object {
        const val ITERACOES = 5
        const val ROLAGENS = 6
        const val ESPERA_MS = 10_000L
    }
}
