package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.filter.TextoNormalizado

/** A partir deste tamanho, a lista ganha um campo de busca. */
private const val OPCOES_PARA_BUSCAR = 10

/** Conteúdo do [PainelEscolha]: título, busca nas listas longas e as opções. */
@Composable
internal fun <T> ListaEscolha(
    titulo: String,
    opcoes: List<Pair<T, String>>,
    selecionado: T?,
    onEscolher: (T) -> Unit,
    tag: String,
) {
    var busca by rememberSaveable { mutableStateOf("") }
    val termo = TextoNormalizado.normalizar(busca)
    val visiveis = if (termo.isEmpty()) opcoes else opcoes.filter { TextoNormalizado.normalizar(it.second).contains(termo) }
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TituloTela(titulo, Modifier.padding(horizontal = 4.dp))
        if (opcoes.size >= OPCOES_PARA_BUSCAR) CampoBusca(busca, { busca = it }, rotulo = stringResource(R.string.buscar_opcao))
        Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()).semantics { selectableGroup() }) {
            visiveis.forEach { (valor, nome) ->
                ItemEscolha(nome, valor == selecionado, { onEscolher(valor) }, Modifier.testTag("$tag:$valor"))
            }
        }
    }
}
