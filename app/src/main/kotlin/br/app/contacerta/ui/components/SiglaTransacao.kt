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
        val texto = if (item.tipo == TipoItem.TRANSFERENCIA) SIGLA_TRANSFERENCIA else sigla(item)
        LinhaUnica(texto, MaterialTheme.typography.labelLarge.copy(color = cor))
    }
}

private const val SIGLA_TRANSFERENCIA = "TR"
private val PALAVRAS_PEQUENAS = setOf("e", "de", "da", "do", "das", "dos", "a", "o")

/**
 * Sigla da categoria (o detalhe sem a parcela "1/6 • "): a primeira letra de duas palavras ("Não Classificado" → "NC")
 * ou, com uma palavra só, as duas primeiras letras ("Moradia" → "MO").
 */
internal fun sigla(item: ItemLancamento): String {
    val categoria = item.detalhe.removePrefix(item.parcela?.let { "$it • " }.orEmpty()).substringBefore(" • ")
    val palavras = categoria.split(' ', '-').filter { it.isNotBlank() && it.lowercase() !in PALAVRAS_PEQUENAS }
    val letras = if (palavras.size >= 2) palavras.take(2).map { it.first() }.joinToString("") else categoria.filter(Char::isLetter).take(2)
    return letras.uppercase()
}
