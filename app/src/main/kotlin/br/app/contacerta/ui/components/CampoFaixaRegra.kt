package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import br.app.contacerta.R

/**
 * Uma faixa da regra 50/30/20 nas Metas, no visual dos outros formulários: um cartão com o nome, que a pessoa pode
 * trocar, e o percentual.
 */
@Composable
fun CampoFaixaRegra(
    nome: String,
    onNome: (String) -> Unit,
    percentual: String,
    onPercentual: (String) -> Unit,
    tagNome: String,
    tagPercentual: String,
) {
    Cartao(Modifier.fillMaxWidth()) {
        LinhaTexto(stringResource(R.string.metas_nome), nome, onNome, null, Modifier.testTag(tagNome))
        DivisorCartao()
        LinhaTexto(
            stringResource(R.string.metas_meta),
            percentual,
            onPercentual,
            null,
            Modifier.testTag(tagPercentual),
            teclado = KeyboardType.Number,
        )
    }
}
