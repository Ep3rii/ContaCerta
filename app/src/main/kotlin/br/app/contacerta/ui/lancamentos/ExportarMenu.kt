package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.data.repo.FormatoExportacao

/** Identificadores da exportação para testes de UI. */
object TagsExportar {
    const val MENU = "exportar_menu"
    const val CSV = "exportar_csv"
    const val XLSX = "exportar_xlsx"
    const val SALVAR = "exportar_salvar"
    const val COMPARTILHAR = "exportar_compartilhar"
}

/**
 * Botão "Exportar" da lista (FR-024, US4-7): escolhe CSV ou XLSX e depois salvar em arquivo (seletor do
 * Android) ou compartilhar. O arquivo contém a lista atual: período global, busca, filtros e ordenação.
 */
@Composable
fun ExportarMenu(
    onSalvar: (FormatoExportacao) -> Unit,
    onCompartilhar: (FormatoExportacao) -> Unit,
    abrirAgora: Boolean = false,
    onAberto: () -> Unit = {},
) {
    var menuAberto by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(abrirAgora) {
        if (abrirAgora) {
            menuAberto = true
            onAberto()
        }
    }
    var formato by rememberSaveable { mutableStateOf<FormatoExportacao?>(null) }
    Box {
        IconButton(onClick = { menuAberto = true }, modifier = Modifier.testTag(TagsExportar.MENU)) {
            Icon(Icons.Filled.Download, contentDescription = stringResource(R.string.exportar))
        }
        DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.exportar_csv)) },
                onClick = {
                    menuAberto = false
                    formato = FormatoExportacao.CSV
                },
                modifier = Modifier.testTag(TagsExportar.CSV),
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.exportar_xlsx)) },
                onClick = {
                    menuAberto = false
                    formato = FormatoExportacao.XLSX
                },
                modifier = Modifier.testTag(TagsExportar.XLSX),
            )
        }
    }
    formato?.let { f ->
        AlertDialog(
            onDismissRequest = { formato = null },
            title = { Text(stringResource(R.string.exportar_como_titulo, f.extensao.uppercase())) },
            text = { Text(stringResource(R.string.exportar_como_texto)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        formato = null
                        onSalvar(f)
                    },
                    modifier = Modifier.testTag(TagsExportar.SALVAR),
                ) { Text(stringResource(R.string.exportar_salvar)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        formato = null
                        onCompartilhar(f)
                    },
                    modifier = Modifier.testTag(TagsExportar.COMPARTILHAR),
                ) { Text(stringResource(R.string.exportar_compartilhar)) }
            },
        )
    }
}
