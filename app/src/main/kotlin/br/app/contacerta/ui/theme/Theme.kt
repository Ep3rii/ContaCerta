package br.app.contacerta.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Cores semânticas de valores (verde = entrada/positivo, vermelho = saída/negativo), com contraste AA. */
@Immutable
data class CoresFinanceiras(
    val entrada: Color,
    val saida: Color,
    val transferencia: Color,
)

internal val CoresClaras = CoresFinanceiras(Color(0xFF0B7D3E), Color(0xFFC62F35), Color(0xFF2459C9))
internal val CoresEscuras = CoresFinanceiras(Color(0xFF2BD47A), Color(0xFFFF9EA1), Color(0xFF8DB4FF))

val LocalCoresFinanceiras = staticCompositionLocalOf { CoresClaras }

/** Cores da marca que o Material não cobre: cartão de saldo, logo e faixas da regra 50/30/20. */
@Immutable
data class CoresMarca(
    val destaque: Color,
    val bordaDestaque: Color,
    val logoLetra: Color,
    val logoSinal: Color,
    val avisoFundo: Color,
    val avisoTexto: Color,
) {
    val sobreDestaque = Color.White
    val sobreDestaqueSuave = Color(0xFFB8C7DC)
    val desejos = Color(0xFFF5A524)
    val futuro = Color(0xFF12A150)
    val barraReceitas = Color(0xFF12A150)
    val barraDespesas = Color(0xFFE5484D)
}

internal val MarcaClara =
    CoresMarca(Color(0xFF0B2545), Color(0xFF0B2545), Color(0xFF0B2545), Color(0xFF12A150), Color(0xFFFEF3DC), Color(0xFF8A5A00))
internal val MarcaEscura =
    CoresMarca(Color(0xFF0E3A6B), Color(0xFF2A5590), Color.White, Color(0xFF2BD47A), Color(0xFF3F4450), Color(0xFFFFD48A))

val LocalCoresMarca = staticCompositionLocalOf { MarcaClara }

// Cores da spec 003. Os contrastes (WCAG AA) são conferidos em ContrasteTest.
internal val Claro: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF0B7D3E),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE7F7EE),
        onPrimaryContainer = Color(0xFF0B5E30),
        inversePrimary = Color(0xFF2BD47A),
        secondary = Color(0xFF0B2545),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE7F7EE),
        onSecondaryContainer = Color(0xFF0B5E30),
        tertiary = Color(0xFF2459C9),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFEAF1FE),
        onTertiaryContainer = Color(0xFF173E91),
        error = Color(0xFFC62F35),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFDECEC),
        onErrorContainer = Color(0xFF8C1D22),
        background = Color(0xFFF4F7FB),
        onBackground = Color(0xFF1F2A37),
        surface = Color(0xFFF4F7FB),
        onSurface = Color(0xFF1F2A37),
        surfaceVariant = Color(0xFFE8EDF4),
        onSurfaceVariant = Color(0xFF536178),
        surfaceTint = Color(0xFF0B7D3E),
        inverseSurface = Color(0xFF0B2545),
        inverseOnSurface = Color(0xFFFFFFFF),
        outline = Color(0xFF738197),
        outlineVariant = Color(0xFFE2E8F0),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFE2E8F0),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFFFF),
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerHigh = Color(0xFFFFFFFF),
        surfaceContainerHighest = Color(0xFFE8EDF4),
    )

internal val Escuro: ColorScheme =
    darkColorScheme(
        primary = Color(0xFF2BD47A),
        onPrimary = Color(0xFF0B2545),
        primaryContainer = Color(0xFF174B61),
        onPrimaryContainer = Color(0xFFBFF3D6),
        inversePrimary = Color(0xFF0B7537),
        secondary = Color(0xFF8DB4FF),
        onSecondary = Color(0xFF0B2545),
        secondaryContainer = Color(0xFF174B61),
        onSecondaryContainer = Color(0xFFBFF3D6),
        tertiary = Color(0xFF8DB4FF),
        onTertiary = Color(0xFF0B2545),
        tertiaryContainer = Color(0xFF264676),
        onTertiaryContainer = Color(0xFFDCE7FF),
        error = Color(0xFFFF9EA1),
        onError = Color(0xFF4A0E12),
        errorContainer = Color(0xFF393C61),
        onErrorContainer = Color(0xFFFFD5D6),
        background = Color(0xFF0B2545),
        onBackground = Color(0xFFE8EEF7),
        surface = Color(0xFF0B2545),
        onSurface = Color(0xFFE8EEF7),
        surfaceVariant = Color(0xFF21416E),
        onSurfaceVariant = Color(0xFFA9B8CE),
        surfaceTint = Color(0xFF2BD47A),
        inverseSurface = Color(0xFFE8EEF7),
        inverseOnSurface = Color(0xFF0B2545),
        outline = Color(0xFF8498B7),
        outlineVariant = Color(0xFF21416E),
        surfaceBright = Color(0xFF21416E),
        surfaceDim = Color(0xFF081C36),
        surfaceContainerLowest = Color(0xFF13315C),
        surfaceContainerLow = Color(0xFF13315C),
        surfaceContainer = Color(0xFF0D2A4F),
        surfaceContainerHigh = Color(0xFF13315C),
        surfaceContainerHighest = Color(0xFF21416E),
    )

private val Formas = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp))

/** Tema do app com suporte a claro/escuro (FR-037). */
@Composable
fun ContaCertaTheme(
    escuro: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalCoresFinanceiras provides if (escuro) CoresEscuras else CoresClaras,
        LocalCoresMarca provides if (escuro) MarcaEscura else MarcaClara,
    ) {
        MaterialTheme(colorScheme = if (escuro) Escuro else Claro, shapes = Formas, typography = Tipografia, content = content)
    }
}
