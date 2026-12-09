package br.app.contacerta.ui.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/** Texto curto que encolhe até caber numa linha (fonte ampliada — FR-037). */
@Composable
fun LinhaUnica(
    texto: String,
    estilo: TextStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        texto,
        style = estilo,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 4.sp, maxFontSize = estilo.fontSize),
        modifier = modifier,
    )
}
