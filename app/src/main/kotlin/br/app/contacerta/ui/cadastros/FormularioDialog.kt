package br.app.contacerta.ui.cadastros

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.CampoTexto
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.LinhaInterruptor

/** Diálogo comum dos cadastros: nome, campos extras, "arquivado", salvar, excluir e cancelar. */
@Composable
fun FormularioDialog(
    titulo: String,
    nome: String,
    erro: ErroCadastro?,
    onNome: (String) -> Unit,
    arquivado: Boolean?,
    rotuloArquivado: String,
    onArquivado: (Boolean) -> Unit,
    onSalvar: () -> Unit,
    onExcluir: (() -> Unit)?,
    onCancelar: () -> Unit,
    extras: @Composable () -> Unit = {},
) {
    Janela(
        titulo,
        onCancelar,
        *listOfNotNull(
            onExcluir?.let { AcaoJanela(stringResource(R.string.excluir), it, TagsCadastros.EXCLUIR, perigo = true) },
            AcaoJanela(stringResource(R.string.salvar), onSalvar, TagsCadastros.SALVAR),
        ).toTypedArray(),
    ) {
        CampoTexto(
            nome,
            onNome,
            stringResource(R.string.conta_nome),
            Modifier.testTag(TagsCadastros.NOME),
            erro?.let {
                stringResource(it.mensagem())
            },
        )
        extras()
        if (arquivado != null) LinhaInterruptor(rotuloArquivado, null, arquivado, onArquivado, Modifier.testTag(TagsCadastros.ARQUIVADO))
    }
}
