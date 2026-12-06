package br.app.contacerta.ui.conta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.data.sync.ErroAuth
import kotlinx.coroutines.launch

/** Identificadores da tela de login para testes de UI. */
object TagsEntrar {
    const val EMAIL = "entrar_email"
    const val ENVIAR = "entrar_enviar"
    const val CODIGO = "entrar_codigo"
    const val CONFIRMAR = "entrar_confirmar"
    const val REENVIAR = "entrar_reenviar"
    const val TROCAR_EMAIL = "entrar_trocar_email"
    const val GOOGLE = "entrar_google"
    const val ERRO = "entrar_erro"
}

/** Tela de login (T144). */
@Composable
fun EntrarScreen(
    onConcluido: () -> Unit,
    onVoltar: () -> Unit,
    viewModel: EntrarViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    LaunchedEffect(estado.concluido) { if (estado.concluido) onConcluido() }
    EntrarConteudo(
        estado = estado,
        onEmail = viewModel::alterarEmail,
        onCodigo = viewModel::alterarCodigo,
        onEnviar = viewModel::enviarCodigo,
        onConfirmar = viewModel::verificar,
        onTrocarEmail = viewModel::trocarEmail,
        onGoogle = {
            escopo.launch {
                val nonce = viewModel.novoNonce()
                pedirIdTokenGoogle(contexto, viewModel.googleClientId, nonce.hash)?.let { viewModel.entrarComGoogle(it, nonce) }
            }
        },
        onVoltar = onVoltar,
    )
}

/** Conteúdo sem ViewModel (usado nos screenshots). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntrarConteudo(
    estado: EntrarUiState,
    onEmail: (String) -> Unit,
    onCodigo: (String) -> Unit,
    onEnviar: () -> Unit,
    onConfirmar: () -> Unit,
    onTrocarEmail: () -> Unit,
    onGoogle: () -> Unit,
    onVoltar: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.entrar_titulo)) },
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
            when (estado.etapa) {
                EtapaEntrar.EMAIL -> EtapaEmail(estado, onEmail, onEnviar)
                EtapaEntrar.CODIGO -> EtapaCodigo(estado, onCodigo, onConfirmar, onEnviar, onTrocarEmail)
            }
            estado.erro?.let {
                Text(
                    stringResource(it.mensagem()),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(TagsEntrar.ERRO).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (estado.etapa == EtapaEntrar.EMAIL) {
                Text(stringResource(R.string.entrar_ou), style = MaterialTheme.typography.labelLarge)
                OutlinedButton(
                    onClick = onGoogle,
                    enabled = estado.googleDisponivel && !estado.ocupado,
                    modifier = Modifier.fillMaxWidth().testTag(TagsEntrar.GOOGLE),
                ) { Text(stringResource(R.string.entrar_google)) }
                if (!estado.googleDisponivel) {
                    Text(stringResource(R.string.entrar_google_indisponivel), style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(stringResource(R.string.entrar_aviso_local), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EtapaEmail(
    estado: EntrarUiState,
    onEmail: (String) -> Unit,
    onEnviar: () -> Unit,
) {
    OutlinedTextField(
        value = estado.email,
        onValueChange = onEmail,
        label = { Text(stringResource(R.string.entrar_email)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
        keyboardActions = KeyboardActions(onSend = { onEnviar() }),
        modifier = Modifier.fillMaxWidth().testTag(TagsEntrar.EMAIL),
    )
    Button(
        onClick = onEnviar,
        enabled = !estado.ocupado,
        modifier = Modifier.fillMaxWidth().testTag(TagsEntrar.ENVIAR),
    ) { Text(stringResource(R.string.entrar_enviar_codigo)) }
}

@Composable
private fun EtapaCodigo(
    estado: EntrarUiState,
    onCodigo: (String) -> Unit,
    onConfirmar: () -> Unit,
    onReenviar: () -> Unit,
    onTrocarEmail: () -> Unit,
) {
    Text(stringResource(R.string.entrar_codigo_enviado, estado.email.trim()))
    OutlinedTextField(
        value = estado.codigo,
        onValueChange = onCodigo,
        label = { Text(stringResource(R.string.entrar_codigo)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onConfirmar() }),
        modifier = Modifier.fillMaxWidth().testTag(TagsEntrar.CODIGO),
    )
    Button(
        onClick = onConfirmar,
        enabled = !estado.ocupado,
        modifier = Modifier.fillMaxWidth().testTag(TagsEntrar.CONFIRMAR),
    ) { Text(stringResource(R.string.entrar_confirmar)) }
    TextButton(
        onClick = onReenviar,
        enabled = estado.segundosReenvio == 0 && !estado.ocupado,
        modifier = Modifier.testTag(TagsEntrar.REENVIAR),
    ) {
        Text(
            if (estado.segundosReenvio > 0) {
                stringResource(R.string.entrar_reenviar_em, estado.segundosReenvio)
            } else {
                stringResource(R.string.entrar_reenviar)
            },
        )
    }
    TextButton(onClick = onTrocarEmail, modifier = Modifier.testTag(TagsEntrar.TROCAR_EMAIL)) {
        Text(stringResource(R.string.entrar_trocar_email))
    }
}

private fun ErroAuth.mensagem(): Int =
    when (this) {
        ErroAuth.EMAIL_INVALIDO -> R.string.entrar_erro_email
        ErroAuth.CODIGO_FORMATO -> R.string.entrar_erro_codigo_formato
        ErroAuth.CODIGO_INVALIDO -> R.string.entrar_erro_codigo
        ErroAuth.AGUARDE_REENVIO -> R.string.entrar_erro_aguarde
        ErroAuth.LIMITE_ENVIOS -> R.string.entrar_erro_limite
        ErroAuth.SEM_REDE -> R.string.entrar_erro_rede
        ErroAuth.INDISPONIVEL -> R.string.entrar_erro_indisponivel
    }
