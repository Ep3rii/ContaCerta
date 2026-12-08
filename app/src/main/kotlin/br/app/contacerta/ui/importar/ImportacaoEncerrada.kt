package br.app.contacerta.ui.importar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R

@Composable
internal fun ImportacaoConcluida(
    importados: Int,
    acoes: AcoesImportar,
) {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp).testTag(TagsImportar.CONCLUIDA),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
        Text(
            pluralStringResource(R.plurals.importar_concluida, importados, importados),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        OutlinedButton(onClick = acoes.recomecar) { Text(stringResource(R.string.importar_outra)) }
    }
}

@Composable
internal fun ErroDaImportacao(
    tipo: ErroImportacao,
    acoes: AcoesImportar,
) {
    Column(
        Modifier.fillMaxWidth().padding(top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
        val titulo =
            when (tipo) {
                ErroImportacao.FORMATO -> R.string.importar_erro_formato_titulo
                ErroImportacao.SEM_ABAS -> R.string.importar_erro_sem_abas_titulo
                ErroImportacao.GRAVACAO -> R.string.importar_titulo
            }
        Text(stringResource(titulo), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        val texto = if (tipo == ErroImportacao.GRAVACAO) R.string.importar_erro_gravacao else R.string.importar_erro_formato_texto
        Text(
            stringResource(texto),
            style = MaterialTheme.typography.bodyMedium,
            modifier =
                Modifier.semantics {
                    liveRegion =
                        LiveRegionMode.Polite
                },
        )
        Button(onClick = acoes.escolherArquivo, modifier = Modifier.testTag(TagsImportar.ESCOLHER)) {
            Text(stringResource(R.string.importar_escolher))
        }
    }
}
