package br.app.contacerta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.ui.lancamentos.ItemLancamento
import br.app.contacerta.ui.lancamentos.TipoItem

/** Lançamento da lista, com o menu de editar, duplicar e excluir. */
@Composable
internal fun LinhaLancamento(
    item: ItemLancamento,
    onEditar: (String) -> Unit,
    onDuplicar: (String) -> Unit,
    onExcluir: (ItemLancamento) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val detalhe =
        item.transferenciaDePara?.let { (de, para) -> stringResource(R.string.transferencia_de_para, de, para) }
            ?: item.detalhe
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable { onEditar(item.id) }
                .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                item.descricao,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${DataBr.formatar(item.data)} • $detalhe",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.futuro) AssistChip(onClick = {}, label = { Text(stringResource(R.string.futuro)) })
        }
        val (estilo, prefixo) =
            when (item.tipo) {
                TipoItem.ENTRADA -> EstiloValor.ENTRADA to "+"
                TipoItem.SAIDA -> EstiloValor.SAIDA to "−"
                TipoItem.TRANSFERENCIA -> EstiloValor.TRANSFERENCIA to ""
                TipoItem.MISTO -> EstiloValor.SINAL to ""
            }
        ValorMonetario(item.valor, estilo = estilo, prefixo = prefixo)
        val editar = stringResource(R.string.editar)
        val duplicar = stringResource(R.string.duplicar)
        val excluir = stringResource(R.string.excluir)
        MenuIcone(
            Icons.Filled.MoreVert,
            "$editar, $duplicar, $excluir",
            menu,
            { menu = it },
            listOf(
                OpcaoMenu(editar) { onEditar(item.id) },
                OpcaoMenu(duplicar) { onDuplicar(item.id) },
                OpcaoMenu(excluir) { onExcluir(item) },
            ),
        )
    }
}
