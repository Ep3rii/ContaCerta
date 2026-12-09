package br.app.contacerta.ui.sincronizacao

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.data.backup.BackupCripto
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.CampoSenha
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TextoErro

/** Cria uma senha, digitada duas vezes; [acao] é o texto do botão principal. */
@Composable
internal fun SenhaDialog(
    acao: String,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit,
) {
    var senha by remember { mutableStateOf("") }
    var confirmacao by remember { mutableStateOf("") }
    val erro =
        when {
            senha.length < BackupCripto.SENHA_MINIMA -> R.string.backup_erro_senha_curta
            senha != confirmacao -> R.string.backup_erro_senha_diferente
            else -> null
        }
    Janela(
        stringResource(R.string.sync_senha_titulo),
        onCancelar,
        AcaoJanela(
            acao,
            { onConfirmar(senha) },
            TagsSincronizacao.ESCOLHER_LOCAL,
            ativo =
                erro == null,
        ),
    ) {
        TextoCorpo(stringResource(R.string.sync_senha_aviso))
        CampoSenha(senha, { senha = it }, R.string.backup_senha, TagsSincronizacao.SENHA)
        CampoSenha(confirmacao, { confirmacao = it }, R.string.backup_senha_confirmar, TagsSincronizacao.SENHA_CONFIRMAR)
        if (erro != null && senha.isNotEmpty()) TextoErro(stringResource(erro))
    }
}
