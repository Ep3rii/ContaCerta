package br.app.contacerta.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import br.app.contacerta.R

/** Campo de ordenação; quando [ativa], a seta mostra o sentido, que também é lido pelo leitor de tela. */
@Composable
fun FichaOrdenacao(
    nome: String,
    ativa: Boolean,
    crescente: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sentido = stringResource(if (crescente) R.string.ordem_crescente else R.string.ordem_decrescente)
    val ordenarPor = stringResource(R.string.ordenar_por)
    val seta = if (crescente) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward
    FilterChip(
        selected = ativa,
        onClick = onClick,
        label = { Text(nome, maxLines = 1, softWrap = false) },
        trailingIcon = if (ativa) ({ Icon(seta, contentDescription = null) }) else null,
        modifier = modifier.semantics { contentDescription = if (ativa) "$ordenarPor $nome, $sentido" else nome },
    )
}
