package br.app.contacerta.ui.cadastros

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.regra.GrupoInterno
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
    val escolherSempre = stringResource(R.string.categoria_regra_escolher)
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
        if (form.tipo.temRegra()) {
            SeletorOpcoes<FaixaRegra?>(
                rotulo = stringResource(R.string.regra_titulo),
                opcoes =
                    listOf<Pair<FaixaRegra?, String>>(null to escolherSempre) +
                        FaixaRegra.entries.map { it to stringResource(it.rotulo()) },
                selecionado = estado.faixa(form.grupoPadraoId),
                onSelecionar = { faixa ->
                    onAlterar { f -> f.copy(grupoPadraoId = faixa?.let { GrupoInterno.escolher(it, f.grupoPadraoId, estado.grupos) }) }
                },
                tag = TagsCadastros.REGRA,
            )
        }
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
