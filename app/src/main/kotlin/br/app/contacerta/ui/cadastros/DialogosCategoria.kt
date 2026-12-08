package br.app.contacerta.ui.cadastros

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.ui.components.SeletorOpcoes

@Composable
internal fun CategoriaDialog(
    form: FormCategoria,
    estado: CadastrosUiState,
    onAlterar: ((FormCategoria) -> FormCategoria) -> Unit,
    onSalvar: () -> Unit,
    onExcluir: () -> Unit,
    onCancelar: () -> Unit,
) {
    val nenhum = stringResource(R.string.nenhuma)
    FormularioDialog(
        titulo = stringResource(if (form.id == null) R.string.categoria_nova_titulo else R.string.categoria_editar_titulo),
        nome = form.nome,
        erro = form.erro,
        onNome = { t -> onAlterar { it.copy(nome = t) } },
        arquivado = form.arquivada.takeIf { form.id != null },
        rotuloArquivado = stringResource(R.string.categoria_arquivada),
        onArquivado = { v -> onAlterar { it.copy(arquivada = v) } },
        onSalvar = onSalvar,
        onExcluir = onExcluir.takeIf { form.id != null },
        onCancelar = onCancelar,
    ) {
        SeletorOpcoes(
            rotulo = stringResource(R.string.categoria_tipo),
            opcoes = TipoCategoria.entries.map { it to stringResource(it.rotulo()) },
            selecionado = form.tipo,
            onSelecionar = { t -> onAlterar { it.copy(tipo = t) } },
            tag = TagsCadastros.TIPO,
        )
        SeletorOpcoes<Id?>(
            rotulo = stringResource(R.string.categoria_grupo_padrao),
            opcoes =
                listOf<Pair<Id?, String>>(null to nenhum) +
                    estado.grupos.filter { !it.arquivado || it.id == form.grupoPadraoId }.map { it.id to it.nome },
            selecionado = form.grupoPadraoId,
            onSelecionar = { g -> onAlterar { it.copy(grupoPadraoId = g) } },
            tag = TagsCadastros.GRUPO_PADRAO,
        )
    }
}

@Composable
internal fun SubcategoriaDialog(
    form: FormSubcategoria,
    onAlterar: ((FormSubcategoria) -> FormSubcategoria) -> Unit,
    onSalvar: () -> Unit,
    onExcluir: () -> Unit,
    onCancelar: () -> Unit,
) {
    FormularioDialog(
        titulo = stringResource(if (form.id == null) R.string.subcategoria_nova else R.string.subcategoria_editar_titulo),
        nome = form.nome,
        erro = form.erro,
        onNome = { t -> onAlterar { it.copy(nome = t) } },
        arquivado = form.arquivada.takeIf { form.id != null },
        rotuloArquivado = stringResource(R.string.categoria_arquivada),
        onArquivado = { v -> onAlterar { it.copy(arquivada = v) } },
        onSalvar = onSalvar,
        onExcluir = onExcluir.takeIf { form.id != null },
        onCancelar = onCancelar,
    )
}
