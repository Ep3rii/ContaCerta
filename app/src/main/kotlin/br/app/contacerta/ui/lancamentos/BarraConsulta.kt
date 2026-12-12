package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.filter.CampoOrdenacao
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.ui.components.BotaoTexto
import br.app.contacerta.ui.components.BotaoTextoIcone
import br.app.contacerta.ui.components.CampoBusca
import br.app.contacerta.ui.components.FichaOrdenacao

/** Busca, ordenação e acesso ao painel de filtros. */
@Composable
fun BarraConsulta(
    estado: ListaUiState,
    onTexto: (String) -> Unit,
    onOrdenar: (CampoOrdenacao) -> Unit,
    onAbrirFiltros: () -> Unit,
    onLimpar: () -> Unit,
    acoes: @Composable () -> Unit = {},
    onFiltrar: ((FiltroLancamentos) -> FiltroLancamentos) -> Unit = {},
) {
    val f = estado.filtro
    // No extrato de um banco, o banco é o assunto da tela, não um filtro: não conta nem pede "Limpar filtros".
    val criterios = f.criterios - if (f.contaId != null) 1 else 0
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CampoBusca(f.texto, onTexto, Modifier.testTag(TagsLista.BUSCA))
        // Com a fonte ampliada, as fichas rolam para o lado em vez de quebrar o texto.
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                CampoOrdenacao.DATA to R.string.ordem_data,
                CampoOrdenacao.ENTRADA to R.string.ordem_entrada,
                CampoOrdenacao.SAIDA to R.string.ordem_saida,
            ).forEach { (campo, rotulo) ->
                FichaOrdenacao(
                    stringResource(rotulo),
                    ativa = estado.ordenacao.campo == campo,
                    crescente = estado.ordenacao.crescente,
                    onClick = { onOrdenar(campo) },
                    modifier = Modifier.testTag("lista_ordem_${campo.name}"),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotaoTextoIcone(
                Icons.Filled.FilterList,
                if (criterios > 0) stringResource(R.string.filtros_ativos, criterios) else stringResource(R.string.filtros),
                onAbrirFiltros,
                Modifier.testTag(TagsLista.FILTROS),
            )
            if (criterios > 0) BotaoTexto(stringResource(R.string.limpar_filtros), onLimpar, Modifier.testTag(TagsLista.LIMPAR))
            Spacer(Modifier.weight(1f))
            acoes()
        }
        FichasDoFiltro(estado, onFiltrar)
    }
}
