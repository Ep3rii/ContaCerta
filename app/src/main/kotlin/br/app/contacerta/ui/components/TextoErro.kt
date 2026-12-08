package br.app.contacerta.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

/** Mensagem de erro da tela, anunciada pelo leitor de tela quando aparece. */
@Composable
fun TextoErro(
    texto: String,
    modifier: Modifier = Modifier,
) {
    Text(texto, color = MaterialTheme.colorScheme.error, modifier = modifier.semantics { liveRegion = LiveRegionMode.Assertive })
}
