package br.app.contacerta.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Gera o Baseline Profile: abertura e passagem pelas abas principais (`./gradlew :app:generateBaselineProfile`). */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val regra = BaselineProfileRule()

    /** Percorre abertura e abas para registrar as classes e métodos mais usados. */
    @Test
    fun gerar(): Unit =
        regra.collect(packageName = PACOTE, includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()
            passarPelaPrimeiraAbertura()
            listOf("Relatórios", "50/30/20", "Contas", "Início", "Ver todas").forEach { abrirAba(it) }
        }
}
