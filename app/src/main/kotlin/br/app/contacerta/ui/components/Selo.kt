package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Etiqueta curta de situação; [aviso] usa as cores de atenção. */
@Composable
fun Selo(
    texto: String,
    aviso: Boolean,
    modifier: Modifier = Modifier,
) {
    val marca = LocalCoresMarca.current
    val c = MaterialTheme.colorScheme
    Text(
        texto,
        style = MaterialTheme.typography.labelMedium,
        color = if (aviso) marca.avisoTexto else c.onPrimaryContainer,
        modifier =
            modifier
                .background(if (aviso) marca.avisoFundo else c.primaryContainer, MaterialTheme.shapes.small)
                .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
