package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.cadastros.rotulo

/** Cor, nome e parte da [renda] de cada faixa. Os nomes encolhem para caber ao lado da rosca. */
@Composable
fun LegendaRegra(
    partes: List<Pair<FaixaRegra, Money>>,
    renda: Money,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        partes.forEach { (faixa, valor) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(10.dp).background(faixa.cor(), CircleShape))
                LinhaUnica(stringResource(faixa.rotulo()), MaterialTheme.typography.bodyMedium, Modifier.weight(1f))
                LinhaUnica(PercentualBr.formatar(valor, renda), MaterialTheme.typography.titleSmall)
            }
        }
    }
}
