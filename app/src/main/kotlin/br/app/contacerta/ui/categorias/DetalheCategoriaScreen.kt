package br.app.contacerta.ui.categorias

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.ui.components.BarraTitulo
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.DivisorCartao
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.LinhaTotal
import br.app.contacerta.ui.components.LinhaValor
import br.app.contacerta.ui.components.TextoCartao
import br.app.contacerta.ui.components.TituloSecao

/** Detalhamento de uma categoria por subcategoria, com valor e percentual (US6-4). */
@Composable
fun DetalheCategoriaScreen(
    onVoltar: () -> Unit,
    viewModel: DetalheCategoriaViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        BarraTitulo(stringResource(R.string.detalhe_titulo, estado.nome), onVoltar)
        if (!estado.carregando) DetalheConteudo(estado)
    }
}

/** Lista do detalhe (sem estado). */
@Composable
fun DetalheConteudo(estado: DetalheUiState) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { TituloSecao(estado.periodo.rotulo()) }
        item { if (estado.itens.isEmpty()) TextoCartao(stringResource(R.string.detalhe_vazio)) else ItensDoDetalhe(estado) }
    }
}

@Composable
private fun ItensDoDetalhe(estado: DetalheUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LinhaValor(stringResource(R.string.vg_despesas), estado.total, EstiloValor.SAIDA)
        Cartao(Modifier.fillMaxWidth()) {
            estado.itens.forEachIndexed { i, item ->
                if (i > 0) DivisorCartao()
                val nome = if (item.subcategoriaId == null) stringResource(R.string.sem_subcategoria) else item.nome
                LinhaTotal(nome, item.valor, estado.total)
            }
        }
    }
}
