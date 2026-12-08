package br.app.contacerta.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** SC-005: abertura a frio em menos de 2 s, com e sem o Baseline Profile. */
@RunWith(AndroidJUnit4::class)
class AberturaBenchmark {
    @get:Rule
    val regra = MacrobenchmarkRule()

    private fun medir(modo: CompilationMode) =
        regra.measureRepeated(
            packageName = PACOTE,
            metrics = listOf(StartupTimingMetric()),
            compilationMode = modo,
            startupMode = StartupMode.COLD,
            iterations = ITERACOES,
            setupBlock = { pressHome() },
        ) {
            startActivityAndWait()
        }

    /** Abertura a frio sem compilação prévia (pior caso, primeira execução após instalar). */
    @Test
    fun aberturaAFrioSemProfile(): Unit = medir(CompilationMode.None())

    /** Abertura a frio com o Baseline Profile aplicado (como depois da instalação pela loja). */
    @Test
    fun aberturaAFrioComBaselineProfile(): Unit = medir(CompilationMode.Partial(BaselineProfileMode.Require))

    private companion object {
        const val ITERACOES = 10
    }
}
