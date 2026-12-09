package br.app.contacerta.ui.lancamentos

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.ValorMonetario

/** Confirmação de exclusão mostrando descrição, data e valor (US1-5, Princípio V). */
@Composable
fun ExcluirLancamentoDialog(
    item: ItemLancamento,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    Janela(stringResource(R.string.excluir_titulo), onCancelar, AcaoJanela(stringResource(R.string.excluir), onConfirmar, perigo = true)) {
        TextoCorpo(item.descricao)
        TextoCorpo(DataBr.formatar(item.data))
        ValorMonetario(item.valor)
        if (item.tipo == TipoItem.TRANSFERENCIA && item.transferenciaDePara != null) {
            TextoApoio(stringResource(R.string.excluir_transferencia_aviso))
        }
    }
}
