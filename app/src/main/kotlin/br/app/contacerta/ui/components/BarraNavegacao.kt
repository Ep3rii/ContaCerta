package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.ui.navigation.Destino
import br.app.contacerta.ui.navigation.TAG_NOVO_LANCAMENTO

/** Barra inferior: duas abas de cada lado e o botão de novo lançamento no centro (spec 003); em telas largas, agrupadas. */
@Composable
fun BarraNavegacao(
    rotaAtual: String?,
    onNovo: () -> Unit,
    onDestino: (Destino) -> Unit,
) {
    val esquema = MaterialTheme.colorScheme
    Box {
        Surface(color = esquema.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.windowInsetsPadding(NavigationBarDefaults.windowInsets), horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalDivider()
                // Em telas largas, as abas ficam agrupadas no centro, em volta do botão de novo lançamento.
                BoxWithConstraints(Modifier.widthIn(max = LARGURA_MAXIMA).fillMaxWidth()) {
                    val rotulos = Destino.entries.map { stringResource(it.rotulo) }
                    val largura = maxWidth / (Destino.entries.size + 1) - MARGEM_DA_ABA * 2
                    val tamanho = tamanhoComum(rotulos, largura, MaterialTheme.typography.labelSmall, AMPLIACAO_ROTULOS)
                    Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                        Destino.entries.forEachIndexed { i, d ->
                            if (i == Destino.entries.size / 2) Spacer(Modifier.weight(1f))
                            AbaNavegacao(d, rotaAtual == d.rota, tamanho, { onDestino(d) }, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onNovo,
            shape = CircleShape,
            containerColor = esquema.primary,
            contentColor = esquema.onPrimary,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-6).dp).testTag(TAG_NOVO_LANCAMENTO),
        ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.novo_lancamento)) }
    }
}

/** Até quanto os rótulos das abas crescem com a fonte do sistema (spec 018, A6). */
private const val AMPLIACAO_ROTULOS = 1.3f
