package br.app.contacerta.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.app.contacerta.ui.onboarding.TagsBancos

/** Primeira abertura com a lista sugerida e todos os bancos marcados (spec 016), como nos testes de antes. */
fun AndroidComposeTestRule<*, out ComponentActivity>.usarListaSugerida() {
    onNodeWithText("Usar lista sugerida").performClick()
    escolherTodosOsBancos()
}

/** Na etapa dos bancos: marca todos e continua. */
fun AndroidComposeTestRule<*, out ComponentActivity>.escolherTodosOsBancos() {
    onNodeWithTag(TagsBancos.TODOS).performScrollTo().performClick()
    onNodeWithTag(TagsBancos.CONTINUAR).performScrollTo().performClick()
}
