package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResultadoFaixa
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.cadastros.rotulo

/** Faixa da regra com o percentual, a meta e a barra. */
@Composable
internal fun LinhaFaixa(
    f: ResultadoFaixa,
    receitas: Money,
) {
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Com a fonte ampliada, o percentual desce para a linha de baixo em vez de quebrar o nome.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(f.faixa.rotulo()), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.inicio_faixa, PercentualBr.formatar(f.realizado, receitas), f.meta),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BarraProporcao(f.realizado.cents.toFloat() / receitas.cents, f.faixa.cor())
    }
}
