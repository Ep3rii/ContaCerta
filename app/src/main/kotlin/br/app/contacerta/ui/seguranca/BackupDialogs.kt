package br.app.contacerta.ui.seguranca

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.data.backup.BackupCripto
import br.app.contacerta.data.backup.ModoRestauracao
import br.app.contacerta.data.backup.MotivoBackupInvalido
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.Andamento
import br.app.contacerta.ui.components.CampoSenha
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.OpcaoDescrita
import br.app.contacerta.ui.components.OpcaoUnica
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TextoErro

/** Identificadores dos diálogos de backup para testes de UI. */
object TagsBackup {
    const val COM_SENHA = "backup_com_senha"
    const val SEM_SENHA = "backup_sem_senha"
    const val SENHA = "backup_senha"
    const val SENHA_CONFIRMAR = "backup_senha_confirmar"
    const val ESCOLHER_LOCAL = "backup_escolher_local"
    const val RESTAURAR_SENHA = "restaurar_senha"
    const val RESTAURAR_OK = "restaurar_ok"
    const val MESCLAR = "restaurar_mesclar"
    const val SUBSTITUIR = "restaurar_substituir"
    const val CONFIRMAR_SUBSTITUIR = "restaurar_confirmar_substituir"
    const val RESULTADO = "restaurar_resultado"
}

/** Escolha de senha antes de gerar o backup (contracts/backup-format.md › Geração). */
@Composable
fun GerarBackupDialog(
    onConfirmar: (senha: String?) -> Unit,
    onCancelar: () -> Unit,
) {
    var comSenha by remember { mutableStateOf(true) }
    var senha by remember { mutableStateOf("") }
    var confirmacao by remember { mutableStateOf("") }
    val erro =
        when {
            !comSenha -> null
            senha.length < BackupCripto.SENHA_MINIMA -> R.string.backup_erro_senha_curta
            senha != confirmacao -> R.string.backup_erro_senha_diferente
            else -> null
        }
    Janela(
        stringResource(R.string.backup_titulo),
        onCancelar,
        AcaoJanela(
            stringResource(R.string.backup_escolher_local),
            { onConfirmar(if (comSenha) senha else null) },
            TagsBackup.ESCOLHER_LOCAL,
            ativo = erro == null,
        ),
    ) {
        OpcaoUnica(stringResource(R.string.backup_com_senha), comSenha, { comSenha = true }, Modifier.testTag(TagsBackup.COM_SENHA))
        OpcaoUnica(stringResource(R.string.backup_sem_senha), !comSenha, { comSenha = false }, Modifier.testTag(TagsBackup.SEM_SENHA))
        if (comSenha) {
            CampoSenha(senha, { senha = it }, R.string.backup_senha, TagsBackup.SENHA)
            CampoSenha(confirmacao, { confirmacao = it }, R.string.backup_senha_confirmar, TagsBackup.SENHA_CONFIRMAR)
            TextoApoio(stringResource(R.string.backup_aviso_senha))
            if (erro != null && senha.isNotEmpty()) TextoErro(stringResource(erro))
        } else {
            TextoErro(stringResource(R.string.backup_aviso_sem_senha))
        }
    }
}

/** Diálogos da restauração, conforme a [etapa]. */
@Composable
fun RestauracaoDialogs(
    etapa: EtapaRestauracao,
    onSenha: (String) -> Unit,
    onModo: (ModoRestauracao) -> Unit,
    onConfirmarSubstituir: () -> Unit,
    onFechar: () -> Unit,
) {
    when (etapa) {
        EtapaRestauracao.Nenhuma -> Unit
        EtapaRestauracao.Processando ->
            Janela(stringResource(R.string.restaurar_titulo), {}, cancelar = false) { Andamento(stringResource(R.string.restaurar_lendo)) }
        is EtapaRestauracao.PedirSenha -> PedirSenhaDialog(etapa.senhaIncorreta, onSenha, onFechar)
        is EtapaRestauracao.EscolherModo ->
            Janela(stringResource(R.string.restaurar_modo_titulo), onFechar) {
                TextoCorpo(stringResource(R.string.restaurar_modo_texto, etapa.lancamentos))
                OpcaoDescrita(
                    stringResource(R.string.restaurar_mesclar),
                    stringResource(R.string.restaurar_mesclar_desc),
                    { onModo(ModoRestauracao.MESCLAR) },
                    Modifier.testTag(TagsBackup.MESCLAR),
                )
                OpcaoDescrita(
                    stringResource(R.string.restaurar_substituir),
                    stringResource(R.string.restaurar_substituir_desc),
                    { onModo(ModoRestauracao.SUBSTITUIR) },
                    Modifier.testTag(TagsBackup.SUBSTITUIR),
                    perigo = true,
                )
            }
        EtapaRestauracao.ConfirmarSubstituir ->
            Janela(
                stringResource(R.string.restaurar_substituir_confirmar_titulo),
                onFechar,
                AcaoJanela(
                    stringResource(R.string.restaurar_substituir_confirmar),
                    onConfirmarSubstituir,
                    TagsBackup.CONFIRMAR_SUBSTITUIR,
                    perigo = true,
                ),
            ) { TextoCorpo(stringResource(R.string.restaurar_substituir_confirmar_texto)) }
        is EtapaRestauracao.Concluida -> Informar(stringResource(R.string.restaurar_concluido, etapa.gravados, etapa.ignorados), onFechar)
        is EtapaRestauracao.Erro -> Informar(stringResource(etapa.motivo.mensagem()), onFechar)
    }
}

@Composable
private fun PedirSenhaDialog(
    incorreta: Boolean,
    onSenha: (String) -> Unit,
    onFechar: () -> Unit,
) {
    var senha by remember { mutableStateOf("") }
    Janela(
        stringResource(R.string.restaurar_senha_titulo),
        onFechar,
        AcaoJanela(stringResource(R.string.restaurar_titulo), { onSenha(senha) }, TagsBackup.RESTAURAR_OK, ativo = senha.isNotEmpty()),
    ) {
        TextoCorpo(stringResource(R.string.restaurar_senha_texto))
        CampoSenha(senha, { senha = it }, R.string.restaurar_senha, TagsBackup.RESTAURAR_SENHA)
        if (incorreta) TextoErro(stringResource(R.string.restaurar_senha_incorreta))
    }
}

@Composable
private fun Informar(
    texto: String,
    onFechar: () -> Unit,
) {
    Janela(stringResource(R.string.restaurar_titulo), onFechar, AcaoJanela(stringResource(R.string.ok), onFechar), cancelar = false) {
        TextoCorpo(texto, Modifier.testTag(TagsBackup.RESULTADO))
    }
}

private fun MotivoBackupInvalido?.mensagem(): Int =
    when (this) {
        MotivoBackupInvalido.NAO_E_BACKUP -> R.string.restaurar_erro_nao_backup
        MotivoBackupInvalido.VERSAO_NOVA -> R.string.restaurar_erro_versao
        MotivoBackupInvalido.CONTEUDO_INVALIDO -> R.string.restaurar_erro_conteudo
        null -> R.string.restaurar_erro_leitura
    }
