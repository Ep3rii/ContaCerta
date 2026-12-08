package br.app.contacerta.ui.sincronizacao

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.data.arquivonuvem.VinculoNuvem
import br.app.contacerta.data.backup.BackupCripto
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.conta.formatarInstante
import br.app.contacerta.ui.seguranca.CampoSenha

/** Identificadores da tela de sincronização para testes de UI. */
object TagsSincronizacao {
    const val CRIAR = "sync_criar"
    const val JA_TENHO = "sync_ja_tenho"
    const val LIGAR = "sync_ligar"
    const val SENHA = "sync_senha"
    const val SENHA_CONFIRMAR = "sync_senha_confirmar"
    const val ESCOLHER_LOCAL = "sync_escolher_local"
    const val ATUALIZAR = "sync_atualizar"
    const val DESLIGAR = "sync_desligar"
    const val CARTAO = "sync_cartao"
    const val INTERRUPTOR = "sync_interruptor"
}

/** Ações da tela. */
data class AcoesSincronizacao(
    val onCriar: () -> Unit = {},
    val onJaTenho: () -> Unit = {},
    val onAtualizar: () -> Unit = {},
    val onDesligar: () -> Unit = {},
    val onVoltar: () -> Unit = {},
)

/** Sincronização por arquivo na nuvem da própria pessoa (spec 002). */
@Composable
fun SincronizacaoScreen(
    onVoltar: () -> Unit,
    viewModel: SincronizacaoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var pedirSenha by remember { mutableStateOf(false) }
    var confirmarDesligar by remember { mutableStateOf(false) }
    // Tipo genérico: com "application/zip", alguns serviços acrescentam ".zip" ao nome.
    val criar =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            uri?.let { viewModel.criar(it.toString()) }
        }
    val abrir =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { viewModel.escolherArquivo(it.toString()) }
        }
    SincronizacaoConteudo(
        estado,
        AcoesSincronizacao(
            onCriar = { pedirSenha = true },
            onJaTenho = { abrir.launch(arrayOf("*/*")) },
            onAtualizar = viewModel::atualizar,
            onDesligar = { confirmarDesligar = true },
            onVoltar = onVoltar,
        ),
    )
    if (pedirSenha) {
        SenhaDialog(
            onConfirmar = { senha ->
                pedirSenha = false
                viewModel.prepararCriacao(senha)
                criar.launch(NOME_ARQUIVO)
            },
            onCancelar = { pedirSenha = false },
        )
    }
    if (estado.arquivoEscolhido != null) {
        LigarDialog(estado.ocupado, estado.senhaIncorreta, viewModel::ligar, viewModel::cancelarArquivo)
    }
    if (confirmarDesligar) DesligarDialog(viewModel::desligar) { confirmarDesligar = false }
}

/** Confirma antes de desligar a sincronização neste aparelho. */
@Composable
internal fun DesligarDialog(
    onDesligar: () -> Unit,
    onFechar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(stringResource(R.string.sync_desligar_titulo)) },
        text = { Text(stringResource(R.string.sync_desligar_texto)) },
        confirmButton = {
            TextButton(onClick = {
                onFechar()
                onDesligar()
            }) { Text(stringResource(R.string.sync_desligar)) }
        },
        dismissButton = { TextButton(onClick = onFechar) { Text(stringResource(R.string.cancelar)) } },
    )
}

/** Conteúdo sem ViewModel (usado nos screenshots). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SincronizacaoConteudo(
    estado: SincronizacaoUiState,
    acoes: AcoesSincronizacao,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sync_titulo)) },
                navigationIcon = {
                    IconButton(onClick = acoes.onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (estado.carregando) return@Column
            val vinculo = estado.vinculo
            if (vinculo == null) Desligada(estado.ocupado, acoes) else Ligada(vinculo, estado.ocupado, acoes)
            if (estado.ocupado) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.sync_gravando))
                }
            }
            estado.erro?.let {
                Text(
                    stringResource(it.mensagem(ligada = vinculo != null)),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@Composable
private fun Desligada(
    ocupado: Boolean,
    acoes: AcoesSincronizacao,
) {
    Text(stringResource(R.string.sync_explicacao))
    Text(stringResource(R.string.sync_etapa), style = MaterialTheme.typography.bodySmall)
    Button(onClick = acoes.onCriar, enabled = !ocupado, modifier = Modifier.fillMaxWidth().testTag(TagsSincronizacao.CRIAR)) {
        Text(stringResource(R.string.sync_criar))
    }
    OutlinedButton(onClick = acoes.onJaTenho, enabled = !ocupado, modifier = Modifier.fillMaxWidth().testTag(TagsSincronizacao.JA_TENHO)) {
        Text(stringResource(R.string.sync_ja_tenho))
    }
}

@Composable
private fun Ligada(
    vinculo: VinculoNuvem,
    ocupado: Boolean,
    acoes: AcoesSincronizacao,
) {
    Cartao(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(vinculo.servico.ifEmpty { stringResource(R.string.sync_servico_outro) }, style = MaterialTheme.typography.titleMedium)
            Text(vinculo.nomeArquivo)
            Text(
                if (vinculo.ultimaGravacao == 0L) {
                    stringResource(R.string.sync_ultima_nunca)
                } else {
                    stringResource(R.string.sync_ultima, formatarInstante(vinculo.ultimaGravacao))
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    Text(stringResource(R.string.sync_manual), style = MaterialTheme.typography.bodySmall)
    Button(onClick = acoes.onAtualizar, enabled = !ocupado, modifier = Modifier.fillMaxWidth().testTag(TagsSincronizacao.ATUALIZAR)) {
        Text(stringResource(R.string.sync_atualizar))
    }
    OutlinedButton(onClick = acoes.onDesligar, enabled = !ocupado, modifier = Modifier.fillMaxWidth().testTag(TagsSincronizacao.DESLIGAR)) {
        Text(stringResource(R.string.sync_desligar))
    }
}

@Composable
private fun SenhaDialog(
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
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.sync_senha_titulo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.sync_senha_aviso))
                CampoSenha(senha, { senha = it }, R.string.backup_senha, TagsSincronizacao.SENHA)
                CampoSenha(confirmacao, { confirmacao = it }, R.string.backup_senha_confirmar, TagsSincronizacao.SENHA_CONFIRMAR)
                if (erro != null && senha.isNotEmpty()) {
                    Text(stringResource(erro), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirmar(senha) },
                enabled = erro == null,
                modifier = Modifier.testTag(TagsSincronizacao.ESCOLHER_LOCAL),
            ) { Text(stringResource(R.string.backup_escolher_local)) }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}

/** Pede a senha do arquivo existente; continua aberto se ela estiver errada. */
@Composable
fun LigarDialog(
    ocupado: Boolean,
    incorreta: Boolean,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit,
) {
    var senha by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.sync_ligar_titulo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.sync_ligar_texto))
                CampoSenha(senha, { senha = it }, R.string.sync_ligar_senha, TagsSincronizacao.SENHA)
                if (ocupado) Text(stringResource(R.string.sync_gravando))
                if (incorreta) {
                    Text(
                        stringResource(R.string.restaurar_senha_incorreta),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirmar(senha) },
                enabled = senha.isNotEmpty() && !ocupado,
                modifier = Modifier.testTag(TagsSincronizacao.LIGAR),
            ) { Text(stringResource(R.string.sync_ligar)) }
        },
        dismissButton = { TextButton(onClick = onCancelar, enabled = !ocupado) { Text(stringResource(R.string.cancelar)) } },
    )
}

private const val NOME_ARQUIVO = "contacerta-sincronizacao.contacerta"

internal fun ErroSincronizacao.mensagem(ligada: Boolean): Int =
    when (this) {
        ErroSincronizacao.ACESSO_NAO_MANTIDO -> R.string.sync_erro_acesso
        ErroSincronizacao.GRAVACAO -> R.string.sync_erro_gravacao
        ErroSincronizacao.SENHA_PERDIDA -> R.string.sync_erro_senha_perdida
        ErroSincronizacao.NAO_RECONHECIDO -> if (ligada) R.string.sync_erro_arquivo_ligado else R.string.sync_erro_arquivo
        ErroSincronizacao.GRAVACAO_PENDENTE -> R.string.sync_erro_pendente
    }
