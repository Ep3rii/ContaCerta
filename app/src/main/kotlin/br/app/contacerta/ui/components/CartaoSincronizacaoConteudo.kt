package br.app.contacerta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.sincronizacao.SincronizacaoUiState
import br.app.contacerta.ui.sincronizacao.TagsSincronizacao
import br.app.contacerta.ui.sincronizacao.mensagem

/** Conteúdo sem ViewModel (usado nos screenshots). */
@Composable
fun CartaoSincronizacaoConteudo(
    estado: SincronizacaoUiState,
    onAbrir: () -> Unit = {},
    onAlternar: (Boolean) -> Unit = {},
    onAtualizar: () -> Unit = {},
) {
    val c = MaterialTheme.colorScheme
    val vinculo = estado.vinculo
    val titulo = stringResource(R.string.sync_cartao_titulo)
    Cartao(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier
                        .weight(1f)
                        .clickable(onClickLabel = stringResource(R.string.sync_cartao_abrir), onClick = onAbrir)
                        .heightIn(min = 48.dp)
                        .testTag(TagsSincronizacao.CARTAO),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Com a fonte ampliada (FR-037), o ícone dá lugar ao texto.
                    if (LocalDensity.current.fontScale <= FONTE_AMPLIADA) {
                        Box(Modifier.size(40.dp).background(c.tertiaryContainer, MaterialTheme.shapes.small), Alignment.Center) {
                            Icon(Icons.Filled.Cloud, contentDescription = null, tint = c.tertiary)
                        }
                    }
                    Column {
                        Text(titulo, style = MaterialTheme.typography.titleSmall)
                        Text(estado.resumo(), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = vinculo != null,
                    onCheckedChange = onAlternar,
                    enabled = !estado.carregando && !estado.ocupado,
                    modifier = Modifier.testTag(TagsSincronizacao.INTERRUPTOR).semantics { contentDescription = titulo },
                )
            }
            if (vinculo != null) {
                DivisorCartao()
                UltimaSincronizacao(vinculo, estado.ocupado || estado.emAndamento, onAtualizar)
            }
            estado.erro?.let {
                Text(
                    stringResource(it.mensagem(ligada = vinculo != null)),
                    color = c.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@Composable
private fun SincronizacaoUiState.resumo(): String {
    val v = vinculo
    return when {
        carregando -> ""
        v == null -> stringResource(R.string.sync_cartao_desligada)
        v.servico.isEmpty() -> stringResource(situacao.texto)
        else -> stringResource(R.string.sync_cartao_ligada_em, v.servico, stringResource(situacao.texto))
    }
}
