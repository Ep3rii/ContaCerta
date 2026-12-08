package br.app.contacerta.ui.cadastros

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R

/** Nome e arquivamento de uma subcategoria. */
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
