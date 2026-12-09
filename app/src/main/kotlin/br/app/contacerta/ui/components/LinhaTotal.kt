package br.app.contacerta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.Money

/** Despesa de um item, com a parte dele no [total]. Com [onClick], a seta mostra que abre o detalhe. */
@Composable
fun LinhaTotal(
    nome: String,
    valor: Money,
    total: Money,
    modifier: Modifier = Modifier,
    rotuloClique: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier
            .clickable(enabled = onClick != null, onClickLabel = rotuloClique) { onClick?.invoke() }
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(nome, style = MaterialTheme.typography.bodyLarge)
            Text(PercentualBr.formatar(valor, total), style = MaterialTheme.typography.bodySmall, color = suave)
        }
        ValorMonetario(valor, estilo = EstiloValor.SAIDA, umaLinha = true)
        if (onClick != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = suave)
    }
}
