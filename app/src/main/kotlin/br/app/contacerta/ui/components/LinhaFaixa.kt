package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
 * Faixa da regra com o percentual, a meta e a barra. Necessidades ou Desejos acima da meta ganham o selo "acima da
 * meta" e o percentual em âmbar, como na aba 50/30/20 (spec 017, P3): o estouro não depende de fazer a conta de cabeça.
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(f.faixa.nome(), style = MaterialTheme.typography.bodyMedium)
                if (acima) Selo(stringResource(R.string.faixa_acima_meta), aviso = true)
            }
            Text(
                stringResource(R.string.inicio_faixa, PercentualBr.formatar(f.realizado, receitas), f.meta),
                style = MaterialTheme.typography.bodyMedium,
                color = if (acima) alerta else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BarraProporcao(f.realizado.cents.toFloat() / receitas.cents, f.faixa.cor())
    }
}
