package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.relatorio.MaiorGasto

/** Um dos maiores gastos do período: descrição, data, categoria e conta, e o valor (spec 014, US3). */
@Composable
fun LinhaMaiorGasto(gasto: MaiorGasto) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(gasto.descricao, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val detalhe = listOf(DataBr.formatar(gasto.data), gasto.categoria, gasto.conta).filter { it.isNotBlank() }.joinToString(" • ")
            Text(
                detalhe,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ValorMonetario(
            gasto.valor,
            estilo = EstiloValor.SAIDA,
            prefixo = "−",
            textStyle = MaterialTheme.typography.titleSmall,
            umaLinha = true,
        )
    }
}
