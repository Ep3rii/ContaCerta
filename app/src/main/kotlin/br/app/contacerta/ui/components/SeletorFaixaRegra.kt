package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.ui.cadastros.rotulo

private const val OPCOES_POR_LINHA = 2

/**
 * Onde a saída entra na regra 50/30/20: duas linhas com duas opções, para os nomes caberem inteiros. Com [mostrar], fecha
 * o teclado e rola até aqui: senão, quando só falta esta escolha, "Salvar" parece não responder.
 */
@Composable
fun SeletorFaixaRegra(
    faixa: FaixaRegra?,
    erro: String?,
    mostrar: Boolean,
    onFaixa: (FaixaRegra) -> Unit,
    tag: (FaixaRegra) -> String,
) {
    val posicao = remember { BringIntoViewRequester() }
    val foco = LocalFocusManager.current
    LaunchedEffect(mostrar) {
        if (!mostrar) return@LaunchedEffect
        foco.clearFocus()
        posicao.bringIntoView()
    }
    Column(Modifier.bringIntoViewRequester(posicao).selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.form_regra), style = MaterialTheme.typography.titleSmall)
        FaixaRegra.entries.chunked(OPCOES_POR_LINHA).forEach { linha ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                linha.forEach { opcao ->
                    Pilula(
                        stringResource(opcao.rotulo()),
                        opcao == faixa,
                        { onFaixa(opcao) },
                        Modifier.weight(1f).testTag(tag(opcao)),
                    )
                }
            }
        }
        erro?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
}
