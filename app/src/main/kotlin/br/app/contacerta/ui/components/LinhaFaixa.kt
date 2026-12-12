package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResultadoFaixa
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.cadastros.nome
import br.app.contacerta.ui.theme.LocalCoresMarca

/**
 * Faixa da regra com o percentual, a meta e a barra. Necessidades ou Desejos acima da meta ganham um ícone de alerta
 * ("acima da meta" para o leitor de tela) e o percentual em âmbar (spec 017, P3; spec 018, A3).
 */
@Composable
internal fun LinhaFaixa(
    f: ResultadoFaixa,
    receitas: Money,
) {
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Com a fonte ampliada, o percentual desce para a linha de baixo em vez de quebrar o nome.
        val acima = !f.dentroDaMeta && f.faixa != FaixaRegra.FUTURO
        val alerta = LocalCoresMarca.current.avisoTexto
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(f.faixa.nome(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 8.dp))
            // O alerta fica junto do percentual, sempre à direita (spec 018, A3): o selo empurrava o percentual
            // para a linha de baixo só na faixa que passava da meta.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (acima) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = stringResource(R.string.faixa_acima_meta),
                        tint = alerta,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    stringResource(R.string.inicio_faixa, PercentualBr.formatar(f.realizado, receitas), f.meta),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (acima) alerta else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        BarraProporcao(f.realizado.cents.toFloat() / receitas.cents, f.faixa.cor())
    }
}
