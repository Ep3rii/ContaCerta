package br.app.contacerta.ui.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.LinhaUnica
import br.app.contacerta.ui.components.ValorMonetario
import br.app.contacerta.ui.lancamentos.ItemLancamento
import br.app.contacerta.ui.lancamentos.TipoItem

@Composable
internal fun UltimasTransacoes(
    itens: List<ItemLancamento>,
    acoes: AcoesInicio,
) {
    Column {
        TituloComAcao(R.string.inicio_ultimas, R.string.inicio_ver_todas, acoes.onVerTodas, Modifier.testTag(TagsInicio.VER_TODAS))
        if (itens.isEmpty()) Text(stringResource(R.string.inicio_sem_transacoes), style = MaterialTheme.typography.bodyMedium)
        itens.forEach { LinhaTransacao(it, acoes.onEditar) }
    }
}

@Composable
private fun LinhaTransacao(
    item: ItemLancamento,
    onEditar: (String) -> Unit,
) {
    val (estilo, sinal) =
        when (item.tipo) {
            TipoItem.ENTRADA -> EstiloValor.ENTRADA to "+ "
            TipoItem.SAIDA -> EstiloValor.SAIDA to "− "
            TipoItem.TRANSFERENCIA -> EstiloValor.TRANSFERENCIA to ""
            TipoItem.MISTO -> EstiloValor.SINAL to ""
        }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { onEditar(item.id) }
            .heightIn(min = 52.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SiglaTransacao(item)
        Column(Modifier.weight(1f)) {
            Text(item.descricao, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                item.transferenciaDePara?.let { (de, para) -> stringResource(R.string.transferencia_de_para, de, para) } ?: item.detalhe,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ValorMonetario(item.valor, estilo = estilo, prefixo = sinal, textStyle = MaterialTheme.typography.titleSmall)
    }
}

/** Duas letras da categoria, só decorativas: ela já aparece por extenso ao lado. */
@Composable
private fun SiglaTransacao(item: ItemLancamento) {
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
