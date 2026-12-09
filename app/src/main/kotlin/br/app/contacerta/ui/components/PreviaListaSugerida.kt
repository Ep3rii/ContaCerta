package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

/**
 * O que a lista sugerida traz: um círculo na cor de cada banco, com a inicial, e as categorias de saída e de entrada.
 * Para o leitor de tela, só a [descricao].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreviaListaSugerida(
    contas: List<Pair<String, Int>>,
    saidas: String,
    entradas: String,
    descricao: String,
) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.clearAndSetSemantics { contentDescription = descricao }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            contas.forEach { (nome, cor) ->
                Box(Modifier.size(30.dp).background(Color(cor), CircleShape), contentAlignment = Alignment.Center) {
                    Text(nome.take(1), style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
        Text(saidas, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        Text(entradas, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
    }
}
