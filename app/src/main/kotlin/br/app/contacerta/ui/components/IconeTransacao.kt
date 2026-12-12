package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.ui.lancamentos.ItemLancamento
import br.app.contacerta.ui.lancamentos.TipoItem

/**
 * Tipo do lançamento com o mesmo ícone e as mesmas cores das ações rápidas do Início (seta de entrada, de saída e
 * transferência). Só decorativo: o valor ao lado já diz o tipo pelo sinal e pela cor.
 */
@Composable
internal fun IconeTransacao(item: ItemLancamento) {
    val c = MaterialTheme.colorScheme
    val (icone, fundo, cor) =
        when (item.tipo) {
            TipoItem.ENTRADA -> Triple(Icons.Filled.SouthWest, c.primaryContainer, c.primary)
            TipoItem.SAIDA -> Triple(Icons.Filled.NorthEast, c.errorContainer, c.error)
            TipoItem.TRANSFERENCIA -> Triple(Icons.Filled.SwapHoriz, c.tertiaryContainer, c.tertiary)
            TipoItem.MISTO -> Triple(Icons.Filled.SwapVert, c.surfaceVariant, c.onSurfaceVariant)
        }
    Box(Modifier.size(38.dp).background(fundo, MaterialTheme.shapes.small).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(20.dp))
    }
}
