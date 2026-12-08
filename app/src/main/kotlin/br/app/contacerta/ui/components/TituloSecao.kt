package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Título de um grupo de itens. Com [marca], um ponto dessa cor aparece antes do texto. */
@Composable
fun TituloSecao(
    texto: String,
    modifier: Modifier = Modifier,
    marca: Color? = null,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        marca?.let { Box(Modifier.size(10.dp).background(it, CircleShape)) }
        Text(texto, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
    }
}
