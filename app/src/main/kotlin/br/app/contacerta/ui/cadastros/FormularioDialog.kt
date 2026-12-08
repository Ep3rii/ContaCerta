package br.app.contacerta.ui.cadastros

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R

/** Diálogo comum dos cadastros: nome, campos extras, "arquivado", salvar, excluir e cancelar. */
@Composable
fun FormularioDialog(
    titulo: String,
    nome: String,
    erro: ErroCadastro?,
    onNome: (String) -> Unit,
    arquivado: Boolean?,
    rotuloArquivado: String,
    onArquivado: (Boolean) -> Unit,
    onSalvar: () -> Unit,
    onExcluir: (() -> Unit)?,
    onCancelar: () -> Unit,
    extras: @Composable () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val textoErro =
                    when (erro) {
                        ErroCadastro.NOME_OBRIGATORIO -> stringResource(R.string.erro_obrigatorio)
                        ErroCadastro.NOME_LONGO -> stringResource(R.string.erro_texto_longo)
                        ErroCadastro.NOME_DUPLICADO -> stringResource(R.string.erro_nome_duplicado)
                        null -> null
                    }
                OutlinedTextField(
                    value = nome,
                    onValueChange = onNome,
                    label = { Text(stringResource(R.string.conta_nome)) },
                    isError = textoErro != null,
                    supportingText = textoErro?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag(TagsCadastros.NOME),
                )
                extras()
                if (arquivado != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(rotuloArquivado, modifier = Modifier.weight(1f))
                        Switch(checked = arquivado, onCheckedChange = onArquivado, modifier = Modifier.testTag(TagsCadastros.ARQUIVADO))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSalvar, modifier = Modifier.testTag(TagsCadastros.SALVAR)) { Text(stringResource(R.string.salvar)) }
        },
        dismissButton = {
            Row {
                if (onExcluir != null) {
                    TextButton(onClick = onExcluir, modifier = Modifier.testTag(TagsCadastros.EXCLUIR)) {
                        Text(stringResource(R.string.excluir))
                    }
                }
                TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) }
            }
        },
    )
}
