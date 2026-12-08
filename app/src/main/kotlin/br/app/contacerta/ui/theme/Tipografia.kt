package br.app.contacerta.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import br.app.contacerta.R

@OptIn(ExperimentalTextApi::class)
private fun fonte(
    recurso: Int,
    peso: FontWeight,
) = Font(recurso, peso, variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight)))

/** Textos em geral. */
private val Inter =
    FontFamily(listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { fonte(R.font.inter, it) })

/** Títulos de tela e valores em destaque. */
private val DmSans = FontFamily(listOf(FontWeight.Medium, FontWeight.Bold).map { fonte(R.font.dm_sans, it) })

private fun TextStyle.titulo() = copy(fontFamily = DmSans, fontWeight = FontWeight.Bold)

private fun TextStyle.texto(peso: FontWeight? = fontWeight) = copy(fontFamily = Inter, fontWeight = peso)

/** Tipografia do app: as medidas do Material 3 com DM Sans e Inter, incluídas no APK (funcionam sem internet). */
internal val Tipografia =
    with(Typography()) {
        Typography(
            displayLarge = displayLarge.titulo(),
            displayMedium = displayMedium.titulo(),
            displaySmall = displaySmall.titulo(),
            headlineLarge = headlineLarge.titulo(),
            headlineMedium = headlineMedium.titulo(),
            headlineSmall = headlineSmall.titulo(),
            titleLarge = titleLarge.titulo(),
            titleMedium = titleMedium.texto(FontWeight.SemiBold),
            titleSmall = titleSmall.texto(FontWeight.SemiBold),
            bodyLarge = bodyLarge.texto(),
            bodyMedium = bodyMedium.texto(),
            bodySmall = bodySmall.texto(),
            labelLarge = labelLarge.texto(FontWeight.SemiBold),
            labelMedium = labelMedium.texto(),
            labelSmall = labelSmall.texto(),
        )
    }
