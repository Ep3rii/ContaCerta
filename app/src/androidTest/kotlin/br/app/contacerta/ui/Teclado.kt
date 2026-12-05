package br.app.contacerta.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Fecha o teclado na tela antes de tocar em menus ou botões. Em aparelhos de tela pequena (como o
 * emulador do CI), o teclado aberto cobre o alvo e o toque falha com "Failed to inject touch input".
 */
fun AndroidComposeTestRule<*, out ComponentActivity>.fecharTeclado() {
    runOnUiThread {
        val janela = activity.window
        WindowCompat.getInsetsController(janela, janela.decorView).hide(WindowInsetsCompat.Type.ime())
    }
    waitForIdle()
}
