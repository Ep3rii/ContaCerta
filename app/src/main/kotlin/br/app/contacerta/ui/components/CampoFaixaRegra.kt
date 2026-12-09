package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.app.contacerta.R

/** Uma faixa da regra 50/30/20 nas Metas: o nome, que a pessoa pode trocar, e o percentual. */
@Composable
fun CampoFaixaRegra(
    nome: String,
    onNome: (String) -> Unit,
    percentual: String,
    onPercentual: (String) -> Unit,
    tagNome: String,
    tagPercentual: String,
) {
    val campoNome =
        @Composable { m: Modifier -> CampoTexto(nome, onNome, stringResource(R.string.metas_nome), m.testTag(tagNome)) }
    val campoPercentual =
        @Composable { m: Modifier ->
            CampoTexto(
                percentual,
                onPercentual,
                stringResource(R.string.metas_meta),
                m.testTag(tagPercentual),
                sufixo = "%",
                teclado = KeyboardType.Number,
            )
        }
    // Com a fonte ampliada, o percentual desce para baixo do nome.
    if (LocalDensity.current.fontScale > FONTE_EMPILHAR) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            campoNome(Modifier.fillMaxWidth())
            campoPercentual(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            campoNome(Modifier.weight(PESO_NOME))
            campoPercentual(Modifier.weight(1f - PESO_NOME))
        }
    }
}

private const val PESO_NOME = 0.62f
