package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.ui.lancamentos.ItemLancamento
import br.app.contacerta.ui.lancamentos.TipoItem

/** Duas letras da categoria, só decorativas: ela já aparece por extenso ao lado. */
@Composable
internal fun SiglaTransacao(item: ItemLancamento) {
    val c = MaterialTheme.colorScheme
    val (fundo, cor) =
        when (item.tipo) {
            TipoItem.ENTRADA -> c.primaryContainer to c.onPrimaryContainer
            TipoItem.SAIDA -> c.errorContainer to c.onErrorContainer
            else -> c.tertiaryContainer to c.onTertiaryContainer
        }
    Box(Modifier.size(38.dp).background(fundo, MaterialTheme.shapes.small).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        val sigla = if (item.tipo == TipoItem.TRANSFERENCIA) SIGLA_TRANSFERENCIA else item.detalhe.take(2).uppercase()
        LinhaUnica(sigla, MaterialTheme.typography.labelLarge.copy(color = cor))
    }
}

private const val SIGLA_TRANSFERENCIA = "TR"
