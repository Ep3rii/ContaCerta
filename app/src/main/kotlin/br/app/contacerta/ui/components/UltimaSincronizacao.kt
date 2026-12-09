package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import br.app.contacerta.R
import br.app.contacerta.data.arquivonuvem.VinculoNuvem
import br.app.contacerta.ui.sincronizacao.TagsSincronizacao

/** Quando o arquivo foi gravado e o botão de atualizar. */
@Composable
internal fun UltimaSincronizacao(
    vinculo: VinculoNuvem,
    ocupado: Boolean,
    onAtualizar: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    // Com a fonte ampliada, o botão desce para a linha de baixo.
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            when {
                ocupado -> stringResource(R.string.sync_cartao_atualizando)
                vinculo.ultimaGravacao == 0L -> stringResource(R.string.sync_cartao_nunca)
                else -> stringResource(R.string.sync_cartao_ultima, formatarInstante(vinculo.ultimaGravacao))
            },
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Button(
            onClick = onAtualizar,
            enabled = !ocupado,
            colors = ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = c.onSecondary),
            modifier = Modifier.testTag(TagsSincronizacao.ATUALIZAR),
        ) { Text(stringResource(R.string.sync_cartao_atualizar)) }
    }
}
