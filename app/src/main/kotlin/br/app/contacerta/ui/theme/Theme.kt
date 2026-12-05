package br.app.contacerta.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Cores semânticas de valores (verde = entrada/positivo, vermelho = saída/negativo), com contraste AA. */
@Immutable
data class CoresFinanceiras(
    val entrada: Color,
    val saida: Color,
    val transferencia: Color,
)

private val CoresClaras = CoresFinanceiras(Color(0xFF1B6B3A), Color(0xFFB3261E), Color(0xFF1F5FA8))
private val CoresEscuras = CoresFinanceiras(Color(0xFF7DDBA0), Color(0xFFFFB4AB), Color(0xFFA8C8FF))

val LocalCoresFinanceiras = staticCompositionLocalOf { CoresClaras }

private val Claro: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF14675B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFA1F2DF),
        onPrimaryContainer = Color(0xFF00201B),
        secondary = Color(0xFF4A635E),
        tertiary = Color(0xFF446179),
        error = Color(0xFFB3261E),
    )

private val Escuro: ColorScheme =
    darkColorScheme(
        primary = Color(0xFF85D6C3),
        onPrimary = Color(0xFF00382F),
        primaryContainer = Color(0xFF005045),
        onPrimaryContainer = Color(0xFFA1F2DF),
        secondary = Color(0xFFB1CCC5),
        tertiary = Color(0xFFACCAE5),
        error = Color(0xFFFFB4AB),
    )

/** Tema do app com suporte a claro/escuro (FR-037). */
@Composable
fun ContaCertaTheme(
    escuro: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalCoresFinanceiras provides if (escuro) CoresEscuras else CoresClaras,
    ) {
        MaterialTheme(colorScheme = if (escuro) Escuro else Claro, content = content)
    }
}
