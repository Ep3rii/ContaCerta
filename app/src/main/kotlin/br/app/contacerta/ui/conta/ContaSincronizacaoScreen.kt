package br.app.contacerta.ui.conta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.data.sync.IndicadorSync
import br.app.contacerta.data.sync.ResultadoExclusao
import br.app.contacerta.data.sync.SessaoNuvem
import br.app.contacerta.data.sync.SyncEngine
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.seguranca.DuplaConfirmacaoDialog
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Identificadores da tela de conta para testes de UI. */
object TagsConta {
    const val ENTRAR = "conta_entrar"
    const val INDICADOR = "conta_indicador"
    const val SINCRONIZAR = "conta_sincronizar"
    const val SAIR = "conta_sair"
    const val SAIR_MANTER = "conta_sair_manter"
    const val SAIR_APAGAR = "conta_sair_apagar"
    const val APAGAR_CONFIRMAR = "conta_apagar_confirmar"
    const val ERROS = "conta_erros"
    const val EXCLUIR = "conta_excluir"
    const val FALHA_EXCLUSAO = "conta_falha_exclusao"
}

/** Tela "Conta e sincronização" (T145). */
@Composable
fun ContaSincronizacaoScreen(
    onEntrar: () -> Unit,
    onVoltar: () -> Unit,
    viewModel: ContaSincronizacaoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    ContaSincronizacaoConteudo(estado, onEntrar, viewModel::sincronizarAgora, viewModel::sair, onVoltar, viewModel::excluir)
}

/** Conteúdo sem ViewModel (usado nos screenshots). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContaSincronizacaoConteudo(
    estado: ContaUiState,
    onEntrar: () -> Unit,
    onSincronizar: () -> Unit,
    onSair: (apagarDados: Boolean) -> Unit,
    onVoltar: () -> Unit,
    onExcluir: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.conta_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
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
            val sessao = estado.sessao
            when {
                !estado.nuvemDisponivel -> Text(stringResource(R.string.conta_indisponivel))
                sessao == SessaoNuvem.Carregando -> Text(stringResource(R.string.conta_carregando))
                sessao is SessaoNuvem.Conectado -> {
                    Conectado(estado, sessao, onSincronizar, onSair)
                    ExcluirConta(estado, onExcluir)
                }
                else -> {
                    Text(stringResource(R.string.conta_desconectado))
                    Button(onClick = onEntrar, modifier = Modifier.fillMaxWidth().testTag(TagsConta.ENTRAR)) {
                        Text(stringResource(R.string.conta_entrar))
                    }
                }
            }
        }
    }
}

@Composable
private fun Conectado(
    estado: ContaUiState,
    sessao: SessaoNuvem.Conectado,
    onSincronizar: () -> Unit,
    onSair: (Boolean) -> Unit,
) {
    var dialogo by remember { mutableStateOf(DialogoSair.NENHUM) }
    Text(sessao.email?.let { stringResource(R.string.conta_conectado_como, it) } ?: stringResource(R.string.conta_conectado))
    Cartao(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val indicador = estado.status.indicador
            Text(
                indicador.rotulo(),
                style = MaterialTheme.typography.titleMedium,
                color = if (indicador is IndicadorSync.Erro) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(TagsConta.INDICADOR).semantics { liveRegion = LiveRegionMode.Polite },
            )
            Text(
                estado.status.ultimoSucesso?.let { stringResource(R.string.conta_ultima_sync, formatarInstante(it)) }
                    ?: stringResource(R.string.conta_nunca_sincronizado),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    Button(
        onClick = onSincronizar,
        enabled = !estado.status.emAndamento,
        modifier = Modifier.fillMaxWidth().testTag(TagsConta.SINCRONIZAR),
    ) { Text(stringResource(R.string.conta_sincronizar_agora)) }
    OutlinedButton(
        onClick = { dialogo = DialogoSair.ESCOLHER },
        modifier = Modifier.fillMaxWidth().testTag(TagsConta.SAIR),
    ) { Text(stringResource(R.string.conta_sair)) }
    val erros = estado.status.erros.take(MAX_ERROS)
    if (erros.isNotEmpty()) {
        Text(stringResource(R.string.conta_ultimos_erros), style = MaterialTheme.typography.titleSmall)
        Column(Modifier.testTag(TagsConta.ERROS)) {
            erros.forEach { e ->
                Text("${formatarInstante(e.instante)} — ${mensagemErro(e.codigoErro)}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    DialogosSair(dialogo, estado.status.pendentes, { dialogo = it }, onSair)
}

private enum class DialogoSair { NENHUM, ESCOLHER, CONFIRMAR_APAGAR }

@Composable
private fun ExcluirConta(
    estado: ContaUiState,
    onExcluir: () -> Unit,
) {
    var confirmar by remember { mutableStateOf(false) }
    TextButton(
        onClick = { confirmar = true },
        enabled = !estado.excluindo,
        modifier = Modifier.fillMaxWidth().testTag(TagsConta.EXCLUIR),
    ) {
        Text(
            stringResource(if (estado.excluindo) R.string.conta_excluindo else R.string.conta_excluir),
            color = MaterialTheme.colorScheme.error,
        )
    }
    estado.falhaExclusao?.let { falha ->
        Text(
            stringResource(
                when (falha) {
                    ResultadoExclusao.SEM_REDE -> R.string.conta_excluir_sem_rede
                    ResultadoExclusao.SESSAO_EXPIRADA -> R.string.conta_excluir_sessao
                    else -> R.string.conta_excluir_falha
                },
            ),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag(TagsConta.FALHA_EXCLUSAO).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    if (confirmar) {
        DuplaConfirmacaoDialog(
            R.string.conta_excluir_titulo,
            R.string.conta_excluir_texto,
            R.string.conta_excluir_confirmar_titulo,
            R.string.conta_excluir_confirmar_texto,
            R.string.conta_excluir_confirmar,
            onConfirmar = {
                confirmar = false
                onExcluir()
            },
            onCancelar = { confirmar = false },
        )
    }
}

@Composable
private fun DialogosSair(
    dialogo: DialogoSair,
    pendentes: Int,
    onDialogo: (DialogoSair) -> Unit,
    onSair: (Boolean) -> Unit,
) {
    when (dialogo) {
        DialogoSair.NENHUM -> Unit
        DialogoSair.ESCOLHER ->
            AlertDialog(
                onDismissRequest = { onDialogo(DialogoSair.NENHUM) },
                title = { Text(stringResource(R.string.conta_sair_titulo)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.conta_sair_texto))
                        TextButton(
                            onClick = {
                                onDialogo(DialogoSair.NENHUM)
                                onSair(false)
                            },
                            modifier = Modifier.testTag(TagsConta.SAIR_MANTER),
                        ) { Text(stringResource(R.string.conta_sair_manter)) }
                        TextButton(
                            onClick = { onDialogo(DialogoSair.CONFIRMAR_APAGAR) },
                            modifier = Modifier.testTag(TagsConta.SAIR_APAGAR),
                        ) { Text(stringResource(R.string.conta_sair_apagar), color = MaterialTheme.colorScheme.error) }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = { onDialogo(DialogoSair.NENHUM) }) { Text(stringResource(R.string.cancelar)) } },
            )
        DialogoSair.CONFIRMAR_APAGAR ->
            AlertDialog(
                onDismissRequest = { onDialogo(DialogoSair.NENHUM) },
                title = { Text(stringResource(R.string.conta_apagar_confirmar_titulo)) },
                text = { Text(stringResource(R.string.conta_apagar_confirmar_texto, pendentes)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDialogo(DialogoSair.NENHUM)
                            onSair(true)
                        },
                        modifier = Modifier.testTag(TagsConta.APAGAR_CONFIRMAR),
                    ) { Text(stringResource(R.string.conta_apagar_confirmar), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { onDialogo(DialogoSair.NENHUM) }) { Text(stringResource(R.string.cancelar)) } },
            )
    }
}

@Composable
private fun IndicadorSync.rotulo(): String =
    when (this) {
        IndicadorSync.Sincronizando -> stringResource(R.string.conta_estado_sincronizando)
        is IndicadorSync.Sincronizado -> stringResource(R.string.conta_estado_sincronizado)
        is IndicadorSync.Pendente ->
            if (quantidade >
                0
            ) {
                pluralStringResource(R.plurals.conta_estado_pendente_n, quantidade, quantidade)
            } else {
                stringResource(R.string.conta_estado_pendente)
            }
        is IndicadorSync.Erro ->
            if (sessaoExpirada) stringResource(R.string.conta_estado_sessao) else stringResource(R.string.conta_estado_erro)
    }

@Composable
private fun mensagemErro(codigo: String?): String =
    when (codigo) {
        SyncEngine.CODIGO_SESSAO -> stringResource(R.string.conta_erro_sessao)
        SyncEngine.CODIGO_SEM_REDE -> stringResource(R.string.conta_erro_sem_rede)
        SyncEngine.CODIGO_CONFLITO -> stringResource(R.string.conta_erro_conflito)
        else -> stringResource(R.string.conta_erro_servidor, codigo.orEmpty())
    }

private val FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
private const val MAX_ERROS = 5

/** Instante (epoch ms) no fuso do aparelho, como `dd/MM/aaaa HH:mm`. */
internal fun formatarInstante(
    instante: Long,
    zona: ZoneId = ZoneId.systemDefault(),
): String = FORMATO.format(Instant.ofEpochMilli(instante).atZone(zona))
