package br.app.contacerta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.lancamentos.ItemLancamento
import br.app.contacerta.ui.lancamentos.TipoItem

/** Transação resumida: ícone do tipo, descrição, detalhe e valor. */
@Composable
internal fun LinhaTransacao(
    item: ItemLancamento,
    onEditar: (String) -> Unit,
) {
    val (estilo, sinal) =
        when (item.tipo) {
            TipoItem.ENTRADA -> EstiloValor.ENTRADA to "+"
            TipoItem.SAIDA -> EstiloValor.SAIDA to "−"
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
        IconeTransacao(item)
        // Com a fonte ampliada, o valor desce para baixo da descrição, que ganha 2 linhas (spec 018, A4).
        val valorAbaixo = LocalDensity.current.fontScale > FONTE_AMPLIADA
        val linhas = if (valorAbaixo) 2 else 1
        Column(Modifier.weight(1f)) {
            Text(item.descricao, style = MaterialTheme.typography.bodyMedium, maxLines = linhas, overflow = TextOverflow.Ellipsis)
            Text(
                item.transferenciaDePara?.let { (de, para) -> stringResource(R.string.transferencia_de_para, de, para) } ?: item.detalhe,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = linhas,
                overflow = TextOverflow.Ellipsis,
            )
            if (valorAbaixo) ValorMonetario(item.valor, estilo = estilo, prefixo = sinal, textStyle = MaterialTheme.typography.titleSmall)
        }
        if (!valorAbaixo) ValorMonetario(item.valor, estilo = estilo, prefixo = sinal, textStyle = MaterialTheme.typography.titleSmall)
    }
}
