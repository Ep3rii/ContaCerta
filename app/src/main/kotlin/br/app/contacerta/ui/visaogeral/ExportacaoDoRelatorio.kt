package br.app.contacerta.ui.visaogeral

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import br.app.contacerta.R
import br.app.contacerta.data.files.FormatoRelatorio

/** Liga o seletor de arquivos e o compartilhamento do Android ao [viewModel]; os avisos vão para [onMensagem]. */
@Composable
internal fun lembrarExportacaoDoRelatorio(
    viewModel: ExportarRelatorioViewModel,
    onMensagem: (String) -> Unit,
): AcoesExportarRelatorio {
    val contexto = LocalContext.current
    val recursos = LocalResources.current
    val salvarPdf =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(FormatoRelatorio.PDF.tipoMime)) { uri ->
            uri?.let { viewModel.salvarEm(FormatoRelatorio.PDF, it.toString()) }
        }
    val salvarXlsx =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(FormatoRelatorio.XLSX.tipoMime)) { uri ->
            uri?.let { viewModel.salvarEm(FormatoRelatorio.XLSX, it.toString()) }
        }
    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                EventoRelatorio.Salvo -> onMensagem(recursos.getString(R.string.relatorio_salvo))
                EventoRelatorio.Falha -> onMensagem(recursos.getString(R.string.exportar_erro))
                is EventoRelatorio.Compartilhar -> {
                    val envio =
                        Intent(Intent.ACTION_SEND)
                            .setType(evento.tipoMime)
                            .putExtra(Intent.EXTRA_STREAM, Uri.parse(evento.uri))
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    contexto.startActivity(Intent.createChooser(envio, recursos.getString(R.string.exportar_compartilhar)))
                }
            }
        }
    }
    return AcoesExportarRelatorio(
        onSalvar = { f ->
            val nome = viewModel.nomeSugerido(f)
            if (f == FormatoRelatorio.PDF) salvarPdf.launch(nome) else salvarXlsx.launch(nome)
        },
        onCompartilhar = viewModel::compartilhar,
    )
}
