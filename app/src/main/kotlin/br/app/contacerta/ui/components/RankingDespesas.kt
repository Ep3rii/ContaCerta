package br.app.contacerta.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.app.contacerta.domain.calc.RankingCategorias
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.Id

/**
 * Maiores categorias de despesa, com barra proporcional à maior (US2-4). Tocar abre o detalhe da categoria. Sem [onAbrir]
 * (formas de transação), as linhas só mostram os valores, e a barra cinza fica para "Outras".
 */
@Composable
internal fun RankingDespesas(
    itens: List<TotalCategoria>,
    onAbrir: ((Id) -> Unit)?,
) {
    val total = RankingCategorias.total(itens)
    val maior = itens.maxOf { it.valor.cents }.coerceAtLeast(1)
    Column {
        itens.forEach { c ->
            val id = c.categoriaId
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(if (id == null || onAbrir == null) Modifier else Modifier.clickable { onAbrir(id) })
                    .heightIn(min = 48.dp)
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${c.nome} · ${PercentualBr.formatar(c.valor, total)}", style = MaterialTheme.typography.bodyMedium)
                    ValorMonetario(c.valor, textStyle = MaterialTheme.typography.titleSmall)
                }
                val cor = if (id == null) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.secondary
                BarraProporcao(c.valor.cents.toFloat() / maior, cor)
            }
        }
    }
}
