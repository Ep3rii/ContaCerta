package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Etapa demorada, centralizada: o indicador girando, o que está sendo feito e as ações em [conteudo]. */
@Composable
fun EtapaEmAndamento(
    titulo: String,
    detalhe: String?,
    modifier: Modifier = Modifier,
    conteudo: @Composable () -> Unit = {},
) {
    Column(
        modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator()
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        detalhe?.let { TextoCorpo(it) }
        conteudo()
    }
}
