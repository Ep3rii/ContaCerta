package br.app.contacerta.ui.cadastros

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.domain.repo.TipoCadastro

/** Categorias e subcategorias (FR-014, spec 005): a lista por faixa da regra e, ao tocar numa categoria, a página dela. */
@Composable
fun CategoriasEditScreen(
    onVoltar: () -> Unit,
    viewModel: CadastrosViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var aba by rememberSaveable { mutableStateOf(AbaCategorias.DESPESAS) }
    val rolagem = rememberLazyListState()
    BackHandler(enabled = estado.categoria != null, onBack = viewModel::fecharFormularios)
    val form = estado.categoria
    if (form == null) {
        ListaCategorias(
            estado,
            aba,
            AcoesListaCategorias({ aba = it }, { viewModel.novaCategoria(aba.tipoNovo) }, viewModel::editarCategoria, onVoltar),
            rolagem,
        )
    } else {
        PaginaCategoria(
            form,
            estado,
            AcoesCategoria(
                onAlterar = viewModel::alterarCategoria,
                onSalvar = viewModel::salvarCategoria,
                onExcluir = { form.id?.let { viewModel.pedirExclusao(TipoCadastro.CATEGORIA, it) } },
                onNovaSubcategoria = { form.id?.let(viewModel::novaSubcategoria) },
                onSubcategoria = viewModel::editarSubcategoria,
                onVoltar = viewModel::fecharFormularios,
            ),
        )
    }
    estado.subcategoria?.let { f ->
        SubcategoriaDialog(
            form = f,
            onAlterar = viewModel::alterarSubcategoria,
            onSalvar = viewModel::salvarSubcategoria,
            onExcluir = { f.id?.let { viewModel.pedirExclusao(TipoCadastro.SUBCATEGORIA, it) } },
            onCancelar = viewModel::fecharSubcategoria,
        )
    }
    estado.excluindo?.let { ex ->
        ExcluirCadastroDialog(
            ex.pedido,
            onExcluir = viewModel::excluir,
            onArquivar = viewModel::arquivar,
            onCancelar = viewModel::cancelarExclusao,
        )
    }
}
