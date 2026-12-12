package br.app.contacerta.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

/** Pacote do app medido. */
const val PACOTE = "br.app.contacerta"

private const val ESPERA_MS = 10_000L
private const val ESPERA_CURTA_MS = 2_000L

/**
 * Prepara 10.000 lançamentos com o semeador que só existe no build `benchmarkRelease` (nunca no APK
 * publicado) e encerra o app para a medição começar do zero.
 */
fun MacrobenchmarkScope.semear10Mil() {
    device.executeShellCommand("am broadcast -W -n $PACOTE/.benchmark.SemeadorBenchmark --ei quantidade 10000")
    killProcess()
}

/** Na primeira abertura sem dados, escolhe a lista sugerida com todos os bancos (sem lançamentos de exemplo). */
fun MacrobenchmarkScope.passarPelaPrimeiraAbertura() {
    device.wait(Until.findObject(By.text("Usar lista sugerida")), ESPERA_CURTA_MS)?.click() ?: return
    // Segunda etapa (spec 016): todos os bancos, como antes.
    device.wait(Until.findObject(By.text("Marcar todos")), ESPERA_MS)?.click()
    device.wait(Until.findObject(By.textStartsWith("Continuar com")), ESPERA_MS)?.click()
}

/** Toca numa aba da barra inferior e espera ela aparecer. */
fun MacrobenchmarkScope.abrirAba(nome: String) {
    device.wait(Until.findObject(By.text(nome)), ESPERA_MS)?.click()
    device.waitForIdle()
}
