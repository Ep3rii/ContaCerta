package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Etiqueta curta de situação; [aviso] usa as cores de atenção e [neutro], cinza (o que ainda vai acontecer). */
@Composable
fun Selo(
    texto: String,
    aviso: Boolean,
    modifier: Modifier = Modifier,
    neutro: Boolean = false,
) {
    val marca = LocalCoresMarca.current
    val c = MaterialTheme.colorScheme
    Text(
        texto,
        style = MaterialTheme.typography.labelMedium,
        color =
            when {
                aviso -> marca.avisoTexto
                neutro -> c.onSurfaceVariant
                else -> c.onPrimaryContainer
            },
        modifier =
            modifier
                .background(
                    when {
                        aviso -> marca.avisoFundo
                        neutro -> c.surfaceVariant
                        else -> c.primaryContainer
                    },
                    MaterialTheme.shapes.small,
                )
                .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
