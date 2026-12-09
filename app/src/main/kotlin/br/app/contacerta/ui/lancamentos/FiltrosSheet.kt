package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroFaixa
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.cadastros.nome
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.components.BotaoContorno
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.CampoData
import br.app.contacerta.ui.components.PainelInferior
import br.app.contacerta.ui.components.SeletorOpcoes
import br.app.contacerta.ui.components.TituloTela

/** Identificadores do painel de filtros para testes de UI. */
object TagsFiltros {
    const val CONTA = "filtro_conta"
    const val CATEGORIA = "filtro_categoria"
    const val REGRA = "filtro_regra"
    const val FORMA = "filtro_forma"
    const val MES = "filtro_mes"
    const val DATA_INICIAL = "filtro_data_inicial"
    const val DATA_FINAL = "filtro_data_final"
    const val LIMPAR = "filtro_limpar"
    const val FECHAR = "filtro_fechar"
}

/**
 * Painel de filtros combinados (US3-2): conta, categoria, regra, mês e intervalo de datas. Cada mudança
 * é aplicada na hora; "Limpar filtros" volta ao padrão sem mexer no período global (US3-5).
 * Itens arquivados continuam disponíveis, pois lançamentos antigos podem usá-los.
 */
@Composable
fun FiltrosSheet(
    estado: ListaUiState,
    onFiltrar: ((FiltroLancamentos) -> FiltroLancamentos) -> Unit,
    onLimpar: () -> Unit,
    onFechar: () -> Unit,
) {
    PainelInferior(onFechar) { FiltrosConteudo(estado, onFiltrar, onLimpar, onFechar) }
}

/** Conteúdo do painel de filtros, sem o bottom sheet (usado também nos testes de screenshot). */
@Composable
fun FiltrosConteudo(
    estado: ListaUiState,
    onFiltrar: ((FiltroLancamentos) -> FiltroLancamentos) -> Unit,
    onLimpar: () -> Unit,
    onFechar: () -> Unit,
) {
    val f = estado.filtro
    val todas = stringResource(R.string.filtro_todas)
    val todos = stringResource(R.string.filtro_todos)
    val rotuloInicial = stringResource(R.string.filtro_data_inicial)
    val rotuloFinal = stringResource(R.string.filtro_data_final)
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TituloTela(stringResource(R.string.filtros))
        SeletorOpcoes<Id?>(
            rotulo = stringResource(R.string.campo_conta),
            opcoes = listOf<Pair<Id?, String>>(null to todas) + estado.contas.sortedBy { it.nome }.map { it.id to it.nome },
            selecionado = f.contaId,
            onSelecionar = { id -> onFiltrar { it.copy(contaId = id) } },
            tag = TagsFiltros.CONTA,
            modifier = Modifier.fillMaxWidth(),
        )
        SeletorOpcoes<Id?>(
            rotulo = stringResource(R.string.campo_categoria),
            opcoes = listOf<Pair<Id?, String>>(null to todas) + estado.categorias.sortedBy { it.nome }.map { it.id to it.nome },
            selecionado = f.categoriaId,
            onSelecionar = { id -> onFiltrar { it.copy(categoriaId = id) } },
            tag = TagsFiltros.CATEGORIA,
            modifier = Modifier.fillMaxWidth(),
        )
        SeletorOpcoes<FormaTransacao?>(
            rotulo = stringResource(R.string.forma_titulo),
            opcoes =
                listOf<Pair<FormaTransacao?, String>>(null to todas) +
                    FormaTransacao.entries.map {
                        it to stringResource(it.rotulo())
                    },
            selecionado = f.forma,
            onSelecionar = { forma -> onFiltrar { it.copy(forma = forma) } },
            tag = TagsFiltros.FORMA,
            modifier = Modifier.fillMaxWidth(),
        )
        SeletorOpcoes<FaixaRegra?>(
            rotulo = stringResource(R.string.regra_titulo),
            opcoes = listOf<Pair<FaixaRegra?, String>>(null to todas) + FaixaRegra.entries.map { it to it.nome() },
            selecionado = f.regra?.faixa,
            onSelecionar = { faixa -> onFiltrar { it.copy(regra = faixa?.let { x -> FiltroFaixa.de(x, estado.grupos) }) } },
            tag = TagsFiltros.REGRA,
            modifier = Modifier.fillMaxWidth(),
        )
        SeletorOpcoes<Int?>(
            rotulo = stringResource(R.string.filtro_mes),
            opcoes = listOf<Pair<Int?, String>>(null to todos) + Periodo.MESES.mapIndexed { i, m -> (i + 1) to m },
            selecionado = f.mes,
            onSelecionar = { m -> onFiltrar { it.copy(mes = m) } },
            tag = TagsFiltros.MES,
            modifier = Modifier.fillMaxWidth(),
        )
        CampoData(
            data = f.dataInicial,
            onDataChange = { d -> onFiltrar { it.copy(dataInicial = d) } },
            rotulo = rotuloInicial,
            erro = null,
            modifier = Modifier.fillMaxWidth().testTag(TagsFiltros.DATA_INICIAL),
            onLimpar = { onFiltrar { it.copy(dataInicial = null) } },
        )
        CampoData(
            data = f.dataFinal,
            onDataChange = { d -> onFiltrar { it.copy(dataFinal = d) } },
            rotulo = rotuloFinal,
            erro = null,
            modifier = Modifier.fillMaxWidth().testTag(TagsFiltros.DATA_FINAL),
            onLimpar = { onFiltrar { it.copy(dataFinal = null) } },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotaoContorno(
                stringResource(R.string.limpar_filtros),
                onLimpar,
                Modifier.weight(1f).testTag(TagsFiltros.LIMPAR),
                ativo = f.ativo,
            )
            BotaoPrincipal(stringResource(R.string.fechar), onFechar, Modifier.weight(1f).testTag(TagsFiltros.FECHAR))
        }
    }
}
