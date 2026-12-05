package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.ui.components.ValorMonetario

/** Confirmação de exclusão mostrando descrição, data e valor (US1-5, Princípio V). */
@Composable
fun ExcluirLancamentoDialog(
    item: ItemLancamento,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.excluir_titulo)) },
        text = {
            Column {
                Text(item.descricao)
                Text(DataBr.formatar(item.data))
                ValorMonetario(item.valor)
                if (item.tipo == TipoItem.TRANSFERENCIA && item.transferenciaDePara != null) {
                    Text(stringResource(R.string.excluir_transferencia_aviso))
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirmar) { Text(stringResource(R.string.excluir)) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}
