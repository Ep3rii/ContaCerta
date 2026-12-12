package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R

/** Um filtro em uso na lista (spec 017, E4): mostra qual é e sai com um toque no ✕. */
@Composable
fun FichaFiltro(
    texto: String,
    onRemover: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val remover = stringResource(R.string.filtro_remover, texto)
    InputChip(
        selected = true,
        onClick = onRemover,
        label = { Text(texto) },
        trailingIcon = { Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp)) },
        modifier = modifier.semantics { contentDescription = remover },
    )
}
