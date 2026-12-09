package br.app.contacerta.ui.cadastros

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.ui.components.BarraTitulo
import br.app.contacerta.ui.components.BotaoAdicionar
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.DivisorCartao
import br.app.contacerta.ui.components.LinhaNavegacao
import br.app.contacerta.ui.components.SeletorPilulas
import br.app.contacerta.ui.components.TextoErro
import br.app.contacerta.ui.components.TituloSecao
import br.app.contacerta.ui.components.cor

/** Lista de categorias sem ViewModel (usada também nos screenshots). */
@Composable
fun ListaCategorias(
    estado: CadastrosUiState,
    aba: AbaCategorias,
    acoes: AcoesListaCategorias,
    rolagem: LazyListState = rememberLazyListState(),
) {
    Column(Modifier.fillMaxSize()) {
        BarraTitulo(stringResource(R.string.categorias_titulo), acoes.onVoltar) {
            BotaoAdicionar(stringResource(R.string.categorias_nova), acoes.onNova, Modifier.testTag(TagsCadastros.NOVA_CATEGORIA))
        }
        SeletorPilulas(
            AbaCategorias.entries.map { it to stringResource(it.rotulo) },
            aba,
            acoes.onAba,
            TagsCadastros::aba,
            Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            rolagem,
            PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (estado.erroGravacao) item { TextoErro(stringResource(R.string.cadastro_erro_gravacao)) }
            items(SecaoCategorias.de(estado, aba)) { Secao(it, estado, acoes.onAbrir) }
        }
    }
}

@Composable
private fun Secao(
    secao: SecaoCategorias,
    estado: CadastrosUiState,
    onAbrir: (Categoria) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (secao.faixa?.nome() ?: secao.titulo?.let { stringResource(it) })?.let { TituloSecao(it, marca = secao.faixa?.cor()) }
        Cartao(Modifier.fillMaxWidth()) {
            secao.categorias.forEachIndexed { i, c ->
                if (i > 0) DivisorCartao()
                val subcategorias = estado.subcategoriasPorCategoria[c.id].orEmpty().filter { !it.arquivada }
                LinhaNavegacao(
                    c.nome,
                    { onAbrir(c) },
                    Modifier.testTag(TagsCadastros.categoria(c.id)),
                    detalhe =
                        listOfNotNull(
                            stringResource(R.string.tipo_categoria_ambos).takeIf { c.tipo == TipoCategoria.AMBOS },
                            subcategorias.joinToString(", ") { it.nome }.ifEmpty { null },
                        ).joinToString(" · ").ifEmpty { null },
                )
            }
        }
    }
}
