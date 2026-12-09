package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R

/**
 * Janela de aviso, confirmação ou formulário curto. A última das [acoes] é a principal, e as nulas
 * não aparecem. O botão "Cancelar" aparece antes
 * delas; com [cancelar] falso, não há saída sem escolher uma ação.
 */
@Composable
fun Janela(
    titulo: String,
    onFechar: () -> Unit,
    vararg acoes: AcaoJanela?,
    cancelar: Boolean = true,
    podeCancelar: Boolean = true,
    conteudo: @Composable () -> Unit,
) {
    val botoes = acoes.filterNotNull()
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(titulo) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) { conteudo() } },
        confirmButton = { botoes.lastOrNull()?.let { Botao(it) } },
        dismissButton = {
            FlowRow {
                if (cancelar) BotaoTexto(stringResource(R.string.cancelar), onFechar, ativo = podeCancelar)
                botoes.dropLast(1).forEach { Botao(it) }
            }
        },
    )
}

@Composable
private fun Botao(acao: AcaoJanela) {
    BotaoTexto(acao.texto, acao.onClick, Modifier.testTag(acao.tag), ativo = acao.ativo, perigo = acao.perigo)
}
