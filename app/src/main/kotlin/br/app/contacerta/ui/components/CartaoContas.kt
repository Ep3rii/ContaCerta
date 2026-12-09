package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.contas.ItemConta

/** Cartão com uma linha por conta. */
@Composable
internal fun CartaoContas(
    itens: List<ItemConta>,
    onAbrir: (Id) -> Unit,
    onEditar: (Id?) -> Unit,
) {
    Cartao(Modifier.fillMaxWidth()) {
        itens.forEachIndexed { i, item ->
            if (i > 0) DivisorCartao()
            LinhaConta(item, onAbrir, onEditar)
        }
    }
}
