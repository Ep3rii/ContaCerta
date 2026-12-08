package br.app.contacerta.ui.inicio

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.ui.components.LinhaTransacao
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TituloComAcao
import br.app.contacerta.ui.lancamentos.ItemLancamento

@Composable
internal fun UltimasTransacoes(
    itens: List<ItemLancamento>,
    acoes: AcoesInicio,
) {
    Column {
        TituloComAcao(R.string.inicio_ultimas, R.string.inicio_ver_todas, acoes.onVerTodas, Modifier.testTag(TagsInicio.VER_TODAS))
        if (itens.isEmpty()) TextoCorpo(stringResource(R.string.inicio_sem_transacoes))
        itens.forEach { LinhaTransacao(it, acoes.onEditar) }
    }
}
