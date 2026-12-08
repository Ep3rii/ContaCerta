package br.app.contacerta.ui.seguranca

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.data.backup.BackupCripto
import br.app.contacerta.data.backup.ModoRestauracao
import br.app.contacerta.data.backup.MotivoBackupInvalido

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
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.backup_titulo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Opcao(stringResource(R.string.backup_com_senha), comSenha, TagsBackup.COM_SENHA) { comSenha = true }
                Opcao(stringResource(R.string.backup_sem_senha), !comSenha, TagsBackup.SEM_SENHA) { comSenha = false }
                if (comSenha) {
                    CampoSenha(senha, { senha = it }, R.string.backup_senha, TagsBackup.SENHA)
                    CampoSenha(confirmacao, { confirmacao = it }, R.string.backup_senha_confirmar, TagsBackup.SENHA_CONFIRMAR)
                    Text(stringResource(R.string.backup_aviso_senha), style = MaterialTheme.typography.bodySmall)
                    if (erro != null && senha.isNotEmpty()) {
                        Text(stringResource(erro), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    Text(stringResource(R.string.backup_aviso_sem_senha), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirmar(if (comSenha) senha else null) },
                enabled = erro == null,
                modifier = Modifier.testTag(TagsBackup.ESCOLHER_LOCAL),
            ) { Text(stringResource(R.string.backup_escolher_local)) }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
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
            AlertDialog(
                onDismissRequest = {},
                title = { Text(stringResource(R.string.restaurar_titulo)) },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.restaurar_lendo))
                    }
                },
                confirmButton = {},
            )
        is EtapaRestauracao.PedirSenha -> PedirSenhaDialog(etapa.senhaIncorreta, onSenha, onFechar)
        is EtapaRestauracao.EscolherModo ->
            AlertDialog(
                onDismissRequest = onFechar,
                title = { Text(stringResource(R.string.restaurar_modo_titulo)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.restaurar_modo_texto, etapa.lancamentos))
                        TextButton(onClick = { onModo(ModoRestauracao.MESCLAR) }, modifier = Modifier.testTag(TagsBackup.MESCLAR)) {
                            Column {
                                Text(stringResource(R.string.restaurar_mesclar))
                                Text(stringResource(R.string.restaurar_mesclar_desc), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        TextButton(onClick = { onModo(ModoRestauracao.SUBSTITUIR) }, modifier = Modifier.testTag(TagsBackup.SUBSTITUIR)) {
                            Column {
                                Text(stringResource(R.string.restaurar_substituir), color = MaterialTheme.colorScheme.error)
                                Text(stringResource(R.string.restaurar_substituir_desc), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = onFechar) { Text(stringResource(R.string.cancelar)) } },
            )
        EtapaRestauracao.ConfirmarSubstituir ->
            AlertDialog(
                onDismissRequest = onFechar,
                title = { Text(stringResource(R.string.restaurar_substituir_confirmar_titulo)) },
                text = { Text(stringResource(R.string.restaurar_substituir_confirmar_texto)) },
                confirmButton = {
                    TextButton(onClick = onConfirmarSubstituir, modifier = Modifier.testTag(TagsBackup.CONFIRMAR_SUBSTITUIR)) {
                        Text(stringResource(R.string.restaurar_substituir_confirmar), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = { TextButton(onClick = onFechar) { Text(stringResource(R.string.cancelar)) } },
            )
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
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(stringResource(R.string.restaurar_senha_titulo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.restaurar_senha_texto))
                CampoSenha(senha, { senha = it }, R.string.restaurar_senha, TagsBackup.RESTAURAR_SENHA)
                if (incorreta) Text(stringResource(R.string.restaurar_senha_incorreta), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSenha(senha) }, enabled = senha.isNotEmpty(), modifier = Modifier.testTag(TagsBackup.RESTAURAR_OK)) {
                Text(stringResource(R.string.restaurar_titulo))
            }
        },
        dismissButton = { TextButton(onClick = onFechar) { Text(stringResource(R.string.cancelar)) } },
    )
}

@Composable
private fun Informar(
    texto: String,
    onFechar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(stringResource(R.string.restaurar_titulo)) },
        text = { Text(texto, modifier = Modifier.testTag(TagsBackup.RESULTADO)) },
        confirmButton = { TextButton(onClick = onFechar) { Text(stringResource(android.R.string.ok)) } },
    )
}

@Composable
private fun Opcao(
    texto: String,
    selecionada: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().selectable(selecionada, onClick = onClick, role = Role.RadioButton).testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selecionada, onClick = null)
        Text(texto)
    }
}

/** Campo de senha com o texto oculto. */
@Composable
internal fun CampoSenha(
    valor: String,
    onValor: (String) -> Unit,
    rotulo: Int,
    tag: String,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValor,
        label = { Text(stringResource(rotulo)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

private fun MotivoBackupInvalido?.mensagem(): Int =
    when (this) {
        MotivoBackupInvalido.NAO_E_BACKUP -> R.string.restaurar_erro_nao_backup
        MotivoBackupInvalido.VERSAO_NOVA -> R.string.restaurar_erro_versao
        MotivoBackupInvalido.CONTEUDO_INVALIDO -> R.string.restaurar_erro_conteudo
        null -> R.string.restaurar_erro_leitura
    }
