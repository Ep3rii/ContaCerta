package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.data.files.FormatoRelatorio

/**
 * "Exportar relatório" (spec 014, US4): escolhe PDF ou planilha e, depois, salvar em arquivo ou compartilhar.
 */
@Composable
fun BotaoExportarRelatorio(
    onSalvar: (FormatoRelatorio) -> Unit,
    onCompartilhar: (FormatoRelatorio) -> Unit,
    modifier: Modifier = Modifier,
) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    var formato by rememberSaveable { mutableStateOf(FormatoRelatorio.PDF) }
    OutlinedButton(onClick = { aberto = true }, modifier = modifier.fillMaxWidth().testTag(TAG_EXPORTAR_RELATORIO)) {
        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.relatorio_exportar), modifier = Modifier.padding(start = 8.dp))
    }
    if (!aberto) return
    AlertDialog(
        onDismissRequest = { aberto = false },
        title = { Text(stringResource(R.string.relatorio_exportar)) },
        text = {
            Column {
                TextoApoio(stringResource(R.string.relatorio_exportar_texto))
                FaixaSegmentada(
                    listOf(
                        FormatoRelatorio.PDF to stringResource(R.string.relatorio_pdf),
                        FormatoRelatorio.XLSX to stringResource(R.string.relatorio_planilha),
                    ),
                    formato,
                    { formato = it },
                    { "relatorio_${it.extensao}" },
                    Modifier.padding(top = 12.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                aberto = false
                onSalvar(formato)
            }) { Text(stringResource(R.string.exportar_salvar)) }
        },
        dismissButton = {
            TextButton(onClick = {
                aberto = false
                onCompartilhar(formato)
            }) { Text(stringResource(R.string.exportar_compartilhar)) }
        },
    )
}

/** Etiqueta do botão, para os testes. */
const val TAG_EXPORTAR_RELATORIO = "exportar_relatorio"
