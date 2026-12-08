package br.app.contacerta.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Spec 003: as cores dos dois temas mantêm o contraste WCAG AA (4,5 para texto e 3 para contornos). */
class ContrasteTest {
    private fun contraste(
        a: Color,
        b: Color,
    ): Float {
        val (menor, maior) = listOf(a.luminance(), b.luminance()).sorted()
        return (maior + 0.05f) / (menor + 0.05f)
    }

    private fun conferir(
        c: ColorScheme,
        f: CoresFinanceiras,
        m: CoresMarca,
    ) {
        val fundos = listOf(c.surface, c.surfaceContainerLowest, c.surfaceContainer, c.surfaceContainerHigh)
        val textos = listOf(c.onSurface, c.onSurfaceVariant, c.primary, c.tertiary, c.error, f.entrada, f.saida, f.transferencia)
        val pares =
            fundos.flatMap { fundo -> textos.map { it to fundo } } +
                listOf(
                    c.onPrimary to c.primary,
                    c.onSecondary to c.secondary,
                    c.onTertiary to c.tertiary,
                    c.onError to c.error,
                    c.onPrimaryContainer to c.primaryContainer,
                    c.onSecondaryContainer to c.secondaryContainer,
                    c.onTertiaryContainer to c.tertiaryContainer,
                    c.onErrorContainer to c.errorContainer,
                    c.onSurface to c.surfaceContainerHighest,
                    c.onSurfaceVariant to c.surfaceContainerHighest,
                    c.inverseOnSurface to c.inverseSurface,
                    c.inversePrimary to c.inverseSurface,
                    m.avisoTexto to m.avisoFundo,
                    m.sobreDestaque to m.destaque,
                    m.sobreDestaqueSuave to m.destaque,
                    CoresEscuras.entrada to m.destaque,
                    CoresEscuras.saida to m.destaque,
                )
        pares.forEach { (texto, fundo) -> assertTrue("$texto sobre $fundo: ${contraste(texto, fundo)}", contraste(texto, fundo) >= 4.5f) }
        fundos.forEach { assertTrue("contorno sobre $it: ${contraste(c.outline, it)}", contraste(c.outline, it) >= 3f) }
    }

    @Test
    fun claro() = conferir(Claro, CoresClaras, MarcaClara)

    @Test
    fun escuro() = conferir(Escuro, CoresEscuras, MarcaEscura)
}
