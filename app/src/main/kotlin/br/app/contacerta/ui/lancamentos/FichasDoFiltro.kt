package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.ui.cadastros.nome
import br.app.contacerta.ui.components.FichaFiltro

/**
 * Filtros em uso como fichas removíveis (spec 017, E4): a pessoa vê quais são sem abrir o painel. A busca já aparece no
 * campo dela, e o banco do extrato é o assunto da tela; os dois ficam de fora.
 */
@Composable
internal fun FichasDoFiltro(
    estado: ListaUiState,
    onFiltrar: ((FiltroLancamentos) -> FiltroLancamentos) -> Unit,
) {
    val f = estado.filtro
    val fichas = mutableListOf<Pair<String, (FiltroLancamentos) -> FiltroLancamentos>>()
    f.categoriaId?.let { id ->
        estado.categorias.firstOrNull { it.id == id }?.let { c -> fichas += c.nome to { it.copy(categoriaId = null) } }
    }
    f.regra?.let { r -> fichas += r.faixa.nome() to { it.copy(regra = null) } }
    f.forma?.let { forma -> fichas += stringResource(forma.rotulo()) to { it.copy(forma = null) } }
    f.mes?.let { m -> fichas += Periodo.MESES[m - 1] to { it.copy(mes = null) } }
    f.dataInicial?.let { d -> fichas += stringResource(R.string.filtro_desde, DataBr.formatar(d)) to { it.copy(dataInicial = null) } }
    f.dataFinal?.let { d -> fichas += stringResource(R.string.filtro_ate, DataBr.formatar(d)) to { it.copy(dataFinal = null) } }
    if (fichas.isEmpty()) return
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        fichas.forEachIndexed { i, (texto, remover) -> FichaFiltro(texto, { onFiltrar(remover) }, Modifier.testTag("lista_ficha_$i")) }
    }
}
