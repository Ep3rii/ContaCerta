package br.app.contacerta.ui.seguranca

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.Preferencias
import br.app.contacerta.ui.components.SeletorOpcoes

/** Identificadores da tela de Segurança para testes de UI. */
object TagsSeguranca {
    const val BLOQUEIO = "seg_bloqueio"
    const val TEMPO = "seg_tempo"
    const val OCULTAR = "seg_ocultar"
    const val GERAR = "seg_gerar_backup"
    const val RESTAURAR = "seg_restaurar_backup"
    const val APAGAR = "seg_apagar_dados"
}

/** Estado da tela sem ViewModel (screenshots). */
data class SegurancaUiState(
    val prefs: Preferencias,
    val autenticacaoDisponivel: Boolean,
)

/** Ações da tela. */
data class AcoesSeguranca(
    val onBloqueio: (Boolean) -> Unit = {},
    val onTempo: (Int) -> Unit = {},
    val onOcultar: (Boolean) -> Unit = {},
    val onGerarBackup: () -> Unit = {},
    val onRestaurar: () -> Unit = {},
    val onApagar: () -> Unit = {},
    val onVoltar: () -> Unit = {},
)

/** Tela "Segurança e backup" (T162). */
@Composable
fun SegurancaScreen(
    onVoltar: () -> Unit,
    viewModel: SegurancaViewModel = hiltViewModel(),
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val restauracao by viewModel.restauracao.collectAsStateWithLifecycle()
    val aviso by viewModel.aviso.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var gerarAberto by remember { mutableStateOf(false) }
    var senhaBackup by remember { mutableStateOf<String?>(null) }
    var apagarAberto by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val salvar =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
            uri?.let { viewModel.gerarBackup(it.toString(), senhaBackup) }
            senhaBackup = null
        }
    val abrir =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { viewModel.abrirBackup(it.toString()) }
        }
    val textoAviso =
        aviso?.let {
            stringResource(
                if (it ==
                    AvisoSeguranca.BACKUP_SALVO
                ) {
                    R.string.backup_salvo
                } else {
                    R.string.backup_erro_salvar
                },
            )
        }
    LaunchedEffect(textoAviso) {
        if (textoAviso != null) {
            snackbar.showSnackbar(textoAviso)
            viewModel.avisoExibido()
        }
    }
    val p = prefs ?: return
    SegurancaConteudo(
        SegurancaUiState(p, viewModel.autenticacaoDisponivel(contexto)),
        AcoesSeguranca(
            onBloqueio = viewModel::alterarBloqueio,
            onTempo = viewModel::alterarTempo,
            onOcultar = viewModel::alterarOcultar,
            onGerarBackup = { gerarAberto = true },
            onRestaurar = { abrir.launch(arrayOf("*/*")) },
            onApagar = { apagarAberto = true },
            onVoltar = onVoltar,
        ),
        snackbar,
    )
    if (gerarAberto) {
        GerarBackupDialog(
            onConfirmar = { senha ->
                gerarAberto = false
                senhaBackup = senha
                salvar.launch(viewModel.nomeSugerido())
            },
            onCancelar = { gerarAberto = false },
        )
    }
    if (apagarAberto) {
        ApagarDadosDialog(
            onConfirmar = {
                apagarAberto = false
                viewModel.apagarDados()
            },
            onCancelar = { apagarAberto = false },
        )
    }
    RestauracaoDialogs(
        restauracao,
        viewModel::informarSenha,
        viewModel::escolherModo,
        viewModel::confirmarSubstituir,
        viewModel::fecharRestauracao,
    )
}

/** Conteúdo sem ViewModel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegurancaConteudo(
    estado: SegurancaUiState,
    acoes: AcoesSeguranca,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.seg_titulo)) },
                navigationIcon = {
                    IconButton(onClick = acoes.onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
            Secao(R.string.seg_secao_protecao)
            val p = estado.prefs
            ListItem(
                headlineContent = { Text(stringResource(R.string.seg_bloqueio)) },
                supportingContent = {
                    Text(
                        stringResource(
                            if (estado.autenticacaoDisponivel) R.string.seg_bloqueio_desc else R.string.seg_bloqueio_indisponivel,
                        ),
                    )
                },
                trailingContent = {
                    Switch(
                        checked = p.bloqueioAtivo,
                        onCheckedChange = acoes.onBloqueio,
                        enabled = estado.autenticacaoDisponivel || p.bloqueioAtivo,
                        modifier = Modifier.testTag(TagsSeguranca.BLOQUEIO),
                    )
                },
            )
            if (p.bloqueioAtivo) {
                SeletorOpcoes(
                    rotulo = stringResource(R.string.seg_tempo),
                    opcoes = Preferencias.TEMPOS_BLOQUEIO_S.map { it to stringResource(rotuloTempo(it)) },
                    selecionado = p.tempoBloqueioS,
                    onSelecionar = acoes.onTempo,
                    tag = TagsSeguranca.TEMPO,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
            ListItem(
                headlineContent = { Text(stringResource(R.string.seg_ocultar)) },
                supportingContent = { Text(stringResource(R.string.seg_ocultar_desc)) },
                trailingContent = {
                    Switch(
                        checked = p.ocultarValores,
                        onCheckedChange = acoes.onOcultar,
                        modifier = Modifier.testTag(TagsSeguranca.OCULTAR),
                    )
                },
            )
            HorizontalDivider()
            Secao(R.string.seg_secao_backup)
            Acao(R.string.seg_gerar_backup, R.string.seg_gerar_backup_desc, Icons.Filled.SaveAlt, TagsSeguranca.GERAR, acoes.onGerarBackup)
            Acao(
                R.string.seg_restaurar_backup,
                R.string.seg_restaurar_backup_desc,
                Icons.Filled.Restore,
                TagsSeguranca.RESTAURAR,
                acoes.onRestaurar,
            )
            Text(
                stringResource(R.string.seg_aviso_chave),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            HorizontalDivider()
            Secao(R.string.seg_secao_dados)
            Acao(
                R.string.seg_apagar_dados,
                R.string.seg_apagar_dados_desc,
                Icons.Filled.DeleteForever,
                TagsSeguranca.APAGAR,
                acoes.onApagar,
                perigo = true,
            )
        }
    }
}

@Composable
private fun Secao(titulo: Int) {
    Text(
        stringResource(titulo),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun Acao(
    titulo: Int,
    descricao: Int,
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit,
    perigo: Boolean = false,
) {
    val cor = if (perigo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    ListItem(
        headlineContent = { Text(stringResource(titulo), color = cor) },
        supportingContent = { Text(stringResource(descricao)) },
        leadingContent = { Icon(icone, contentDescription = null, tint = cor) },
        modifier = Modifier.clickable(onClick = onClick).testTag(tag),
    )
}

private fun rotuloTempo(segundos: Int): Int =
    when (segundos) {
        0 -> R.string.seg_tempo_0
        30 -> R.string.seg_tempo_30
        300 -> R.string.seg_tempo_300
        900 -> R.string.seg_tempo_900
        else -> R.string.seg_tempo_60
    }
