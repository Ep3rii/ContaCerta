package br.app.contacerta.ui.sincronizacao

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.CampoSenha
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TextoErro

/** Pede a senha do arquivo existente; continua aberto se ela estiver errada. */
@Composable
fun LigarDialog(
    ocupado: Boolean,
    incorreta: Boolean,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit,
) {
    var senha by remember { mutableStateOf("") }
    Janela(
        stringResource(R.string.sync_ligar_titulo),
        onCancelar,
        AcaoJanela(
            stringResource(R.string.sync_ligar),
            { onConfirmar(senha) },
            TagsSincronizacao.LIGAR,
            ativo =
                senha.isNotEmpty() && !ocupado,
        ),
        podeCancelar = !ocupado,
    ) {
        TextoCorpo(stringResource(R.string.sync_ligar_texto))
        CampoSenha(senha, { senha = it }, R.string.sync_ligar_senha, TagsSincronizacao.SENHA)
        if (ocupado) TextoCorpo(stringResource(R.string.sync_gravando))
        if (incorreta) TextoErro(stringResource(R.string.restaurar_senha_incorreta))
    }
}
