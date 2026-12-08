package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResultadoFaixa
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.ui.cadastros.rotulo

/** Realizado, meta e situação de uma faixa da regra 50/30/20. A [escala] é a fração da renda que enche a barra. */
@Composable
fun CartaoFaixa(
    f: ResultadoFaixa,
    regra: ResultadoRegra,
    escala: Float,
    modifier: Modifier = Modifier,
) {
    val nome = stringResource(f.faixa.rotulo())
    val percentual = PercentualBr.formatar(f.realizado, regra.receitas)
    val meta = stringResource(if (f.faixa == FaixaRegra.FUTURO) R.string.regra_meta_min else R.string.regra_meta_max, f.meta)
    val status = stringResource(if (f.dentroDaMeta) R.string.regra_dentro else R.string.regra_fora)
    val diferenca = valorTexto(regra.diferenca(f))
    val selo =
        when {
            f.dentroDaMeta -> status
            f.faixa == FaixaRegra.FUTURO -> stringResource(R.string.regra_faltam, diferenca)
            else -> stringResource(R.string.regra_acima, diferenca)
        }
    val descricao = stringResource(R.string.regra_faixa_desc, nome, valorTexto(f.realizado), percentual, meta, status)
    val fala = if (f.dentroDaMeta) descricao else "$descricao, $selo"
    Cartao(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = fala }) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.regra_faixa_titulo, nome, f.meta), style = MaterialTheme.typography.titleSmall)
                Selo(selo, aviso = !f.dentroDaMeta)
            }
            Text(
                stringResource(R.string.regra_valor_de_meta, valorTexto(f.realizado), valorTexto(regra.valorMeta(f)), percentual),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BarraComMeta(f.realizado.cents.toFloat() / regra.receitas.cents / escala, f.meta / 100f / escala, f.faixa.cor())
        }
    }
}
