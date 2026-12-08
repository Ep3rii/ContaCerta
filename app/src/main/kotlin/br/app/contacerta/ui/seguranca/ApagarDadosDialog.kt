package br.app.contacerta.ui.seguranca

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R

/** Identificadores do diálogo de apagar dados para testes de UI. */
object TagsApagar {
    const val CONTINUAR = "apagar_continuar"
    const val CONFIRMAR = "apagar_confirmar"
}

/**
 * Dupla confirmação de "Apagar todos os dados deste aparelho" (FR-035a, US8-6). Também serve para outras
 * ações irreversíveis com textos próprios (ex.: excluir a conta).
 */
@Composable
fun DuplaConfirmacaoDialog(
    titulo: Int,
    texto: Int,
    tituloConfirmar: Int,
    textoConfirmar: Int,
    acao: Int,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    var segunda by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(if (segunda) tituloConfirmar else titulo)) },
        text = { Text(stringResource(if (segunda) textoConfirmar else texto)) },
        confirmButton = {
            if (segunda) {
                TextButton(onClick = onConfirmar, modifier = Modifier.testTag(TagsApagar.CONFIRMAR)) {
                    Text(stringResource(acao), color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = { segunda = true }, modifier = Modifier.testTag(TagsApagar.CONTINUAR)) {
                    Text(stringResource(R.string.apagar_continuar))
                }
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}

/** "Apagar todos os dados deste aparelho" com os textos da US8-6. */
@Composable
fun ApagarDadosDialog(
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
): Unit =
    DuplaConfirmacaoDialog(
        R.string.apagar_titulo,
        R.string.apagar_texto,
        R.string.apagar_confirmar_titulo,
        R.string.apagar_confirmar_texto,
        R.string.apagar_confirmar,
        onConfirmar,
        onCancelar,
    )
