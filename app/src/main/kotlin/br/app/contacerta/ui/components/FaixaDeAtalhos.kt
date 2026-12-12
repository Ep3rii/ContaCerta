package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.AtalhoDeDatas

/** Atalhos do período personalizado (spec 020): um toque preenche De e Até. */
@Composable
fun FaixaDeAtalhos(onAtalho: (AtalhoDeDatas) -> Unit) {
    // Quebra em linhas: na janela estreita, uma faixa que rola escondia três dos cinco atalhos.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AtalhoDeDatas.entries.forEach { a ->
            AssistChip(
                onClick = { onAtalho(a) },
                label = { Text(stringResource(a.rotulo())) },
                modifier = Modifier.testTag(TagsPeriodo.atalho(a.name)),
            )
        }
    }
}

private fun AtalhoDeDatas.rotulo(): Int =
    when (this) {
        AtalhoDeDatas.ULTIMOS_7_DIAS -> R.string.atalho_7_dias
        AtalhoDeDatas.ULTIMOS_30_DIAS -> R.string.atalho_30_dias
        AtalhoDeDatas.MES_PASSADO -> R.string.atalho_mes_passado
        AtalhoDeDatas.ULTIMOS_3_MESES -> R.string.atalho_3_meses
        AtalhoDeDatas.ESTE_ANO -> R.string.atalho_este_ano
    }
