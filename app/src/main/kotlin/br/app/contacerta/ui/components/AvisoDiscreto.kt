package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.app.contacerta.ui.theme.LocalCoresMarca

/** Aviso curto que leva à tela onde o problema se resolve. */
@Composable
fun AvisoDiscreto(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val marca = LocalCoresMarca.current
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = marca.avisoFundo,
        contentColor = marca.avisoTexto,
        modifier = modifier.fillMaxWidth(),
    ) { Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) }
}
