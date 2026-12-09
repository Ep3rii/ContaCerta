package br.app.contacerta.ui.seguranca

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.SnackbarHostState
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
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.DivisorCartao
import br.app.contacerta.ui.components.LinhaInterruptor
import br.app.contacerta.ui.components.LinhaNavegacao
import br.app.contacerta.ui.components.SeletorOpcoes
import br.app.contacerta.ui.components.TelaComTitulo
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TituloSecao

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
    var recuperarAberto by remember { mutableStateOf(false) }
    var apagarAberto by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val salvar =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
            uri?.let { viewModel.gerarBackup(it.toString()) }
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
            onRecuperar = { recuperarAberto = true },
            onVoltar = onVoltar,
        ),
        snackbar,
    )
    if (gerarAberto) {
        GerarBackupDialog(
            onConfirmar = { senha ->
                gerarAberto = false
                viewModel.prepararBackup(senha)
                salvar.launch(viewModel.nomeSugerido())
            },
            onCancelar = { gerarAberto = false },
        )
    }
    if (recuperarAberto) RecuperarDialog({ recuperarAberto = false })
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
@Composable
fun SegurancaConteudo(
    estado: SegurancaUiState,
    acoes: AcoesSeguranca,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    TelaComTitulo(stringResource(R.string.seg_titulo), acoes.onVoltar, avisos = snackbar) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Secao(R.string.seg_secao_protecao) { Protecao(estado, acoes) }
            Secao(R.string.seg_secao_backup) {
                LinhaNavegacao(
                    stringResource(R.string.seg_gerar_backup),
                    acoes.onGerarBackup,
                    Modifier.testTag(TagsSeguranca.GERAR),
                    stringResource(R.string.seg_gerar_backup_desc),
                    Icons.Filled.SaveAlt,
                )
                DivisorCartao()
                LinhaNavegacao(
                    stringResource(R.string.seg_restaurar_backup),
                    acoes.onRestaurar,
                    Modifier.testTag(TagsSeguranca.RESTAURAR),
                    stringResource(R.string.seg_restaurar_backup_desc),
                    Icons.Filled.Restore,
                )
            }
            TextoApoio(stringResource(R.string.seg_aviso_chave))
            Secao(R.string.seg_secao_dados) {
                LinhaNavegacao(
                    stringResource(R.string.recuperar_titulo),
                    acoes.onRecuperar,
                    Modifier.testTag(TagsSeguranca.RECUPERAR),
                    stringResource(R.string.recuperar_desc),
                    Icons.Filled.RestoreFromTrash,
                )
                DivisorCartao()
                LinhaNavegacao(
                    stringResource(R.string.seg_apagar_dados),
                    acoes.onApagar,
                    Modifier.testTag(TagsSeguranca.APAGAR),
                    stringResource(R.string.seg_apagar_dados_desc),
                    Icons.Filled.DeleteForever,
                    perigo = true,
                )
            }
        }
    }
}

@Composable
private fun Protecao(
    estado: SegurancaUiState,
    acoes: AcoesSeguranca,
) {
    val p = estado.prefs
    LinhaInterruptor(
        stringResource(R.string.seg_bloqueio),
        stringResource(if (estado.autenticacaoDisponivel) R.string.seg_bloqueio_desc else R.string.seg_bloqueio_indisponivel),
        p.bloqueioAtivo,
        acoes.onBloqueio,
        Modifier.testTag(TagsSeguranca.BLOQUEIO),
        ativo = estado.autenticacaoDisponivel || p.bloqueioAtivo,
    )
    if (p.bloqueioAtivo) {
        SeletorOpcoes(
            rotulo = stringResource(R.string.seg_tempo),
            opcoes = Preferencias.TEMPOS_BLOQUEIO_S.map { it to stringResource(rotuloTempo(it)) },
            selecionado = p.tempoBloqueioS,
            onSelecionar = acoes.onTempo,
            tag = TagsSeguranca.TEMPO,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        )
    }
    DivisorCartao()
    LinhaInterruptor(
        stringResource(R.string.seg_ocultar),
        stringResource(R.string.seg_ocultar_desc),
        p.ocultarValores,
        acoes.onOcultar,
        Modifier.testTag(TagsSeguranca.OCULTAR),
    )
}

@Composable
private fun Secao(
    titulo: Int,
    itens: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TituloSecao(stringResource(titulo))
        Cartao(Modifier.fillMaxWidth()) { itens() }
    }
}

private fun rotuloTempo(segundos: Int): Int =
    when (segundos) {
        0 -> R.string.seg_tempo_0
        30 -> R.string.seg_tempo_30
        300 -> R.string.seg_tempo_300
        900 -> R.string.seg_tempo_900
        else -> R.string.seg_tempo_60
    }
