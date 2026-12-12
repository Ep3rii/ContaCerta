package br.app.contacerta.ui.sincronizacao

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.data.arquivonuvem.DecisaoExclusao
import br.app.contacerta.ui.components.Andamento
import br.app.contacerta.ui.components.BotaoContorno
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.ComoFunciona
import br.app.contacerta.ui.components.TelaComTitulo
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TextoErro

/** Sincronização por arquivo na nuvem da própria pessoa (spec 002). */
@Composable
fun SincronizacaoScreen(
    onVoltar: () -> Unit,
    viewModel: SincronizacaoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var janela by rememberSaveable { mutableStateOf<JanelaSincronizacao?>(null) }
    // Tipo genérico: com "application/zip", alguns serviços acrescentam ".zip" ao nome.
    val criar =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            uri?.let { viewModel.criar(it.toString()) }
        }
    val abrir =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { viewModel.escolherArquivo(it.toString()) }
        }
    val jaTenho = { abrir.launch(arrayOf("*/*")) }
    SincronizacaoConteudo(
        estado,
        AcoesSincronizacao(
            onCriar = { janela = JanelaSincronizacao.SENHA_DO_ARQUIVO_NOVO },
            onJaTenho = jaTenho,
            onAtualizar = viewModel::atualizar,
            onManter = { viewModel.decidirExclusao(DecisaoExclusao.MANTER) },
            onAceitarExclusoes = { viewModel.decidirExclusao(DecisaoExclusao.ACEITAR) },
            onDigitarSenha = viewModel::digitarSenhaNova,
            onTrocarArquivo = { janela = JanelaSincronizacao.TROCAR_ARQUIVO },
            onTrocarSenha = { janela = JanelaSincronizacao.TROCAR_SENHA },
            onDesligar = { janela = JanelaSincronizacao.DESLIGAR },
            onVoltar = onVoltar,
        ),
    )
    val fechar = { janela = null }
    when (janela) {
        JanelaSincronizacao.SENHA_DO_ARQUIVO_NOVO ->
            SenhaDialog(stringResource(R.string.backup_escolher_local), { senha ->
                fechar()
                viewModel.prepararCriacao(senha)
                criar.launch(NOME_ARQUIVO)
            }, fechar)
        JanelaSincronizacao.TROCAR_SENHA ->
            SenhaDialog(stringResource(R.string.sync_trocar_senha), { senha ->
                fechar()
                viewModel.trocarSenha(senha)
            }, fechar)
        JanelaSincronizacao.TROCAR_ARQUIVO ->
            TrocarArquivoDialog({ janela = JanelaSincronizacao.SENHA_DO_ARQUIVO_NOVO }, {
                fechar()
                jaTenho()
            }, fechar)
        JanelaSincronizacao.DESLIGAR -> DesligarDialog(viewModel::desligar, viewModel::apagarArquivo, fechar)
        null -> Unit
    }
    if (estado.arquivoEscolhido != null) {
        LigarDialog(estado.ocupado, estado.senhaIncorreta, viewModel::ligar, viewModel::cancelarArquivo)
    }
}

/** Conteúdo sem ViewModel (usado nos screenshots). */
@Composable
fun SincronizacaoConteudo(
    estado: SincronizacaoUiState,
    acoes: AcoesSincronizacao,
) {
    TelaComTitulo(stringResource(R.string.sync_titulo), acoes.onVoltar) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (estado.carregando) return@Column
            val vinculo = estado.vinculo
            // Primeiro o problema, depois as saídas.
            estado.erro?.let { TextoErro(stringResource(it.mensagem(ligada = vinculo != null))) }
            if (vinculo == null) Desligada(estado.ocupado, acoes) else SincronizacaoLigada(vinculo, estado, acoes)
            if (estado.ocupado) Andamento(stringResource(R.string.sync_gravando))
        }
    }
}

@Composable
private fun Desligada(
    ocupado: Boolean,
    acoes: AcoesSincronizacao,
) {
    // Uma frase e o detalhe atrás de "Como funciona" (spec 017, E8).
    TextoCorpo(stringResource(R.string.sync_resumo))
    ComoFunciona(stringResource(R.string.sync_explicacao) + "\n\n" + stringResource(R.string.sync_etapa))
    BotaoPrincipal(stringResource(R.string.sync_criar), acoes.onCriar, Modifier.testTag(TagsSincronizacao.CRIAR), ativo = !ocupado)
    BotaoContorno(stringResource(R.string.sync_ja_tenho), acoes.onJaTenho, Modifier.testTag(TagsSincronizacao.JA_TENHO), ativo = !ocupado)
}

private const val NOME_ARQUIVO = "contacerta-sincronizacao.contacerta"

internal fun ErroSincronizacao.mensagem(ligada: Boolean): Int =
    when (this) {
        ErroSincronizacao.ACESSO_NAO_MANTIDO -> R.string.sync_erro_acesso
        ErroSincronizacao.GRAVACAO -> R.string.sync_erro_gravacao
        ErroSincronizacao.SENHA_PERDIDA -> R.string.sync_erro_senha_perdida
        ErroSincronizacao.NAO_RECONHECIDO -> if (ligada) R.string.sync_erro_arquivo_ligado else R.string.sync_erro_arquivo
        ErroSincronizacao.GRAVACAO_PENDENTE -> R.string.sync_erro_pendente
        ErroSincronizacao.SEM_ACESSO -> R.string.sync_erro_sem_acesso
        ErroSincronizacao.SENHA_TROCADA -> R.string.sync_erro_senha_trocada
        ErroSincronizacao.EXCLUSAO_EM_MASSA -> R.string.sync_erro_exclusao
        ErroSincronizacao.NAO_APAGADO -> R.string.sync_erro_nao_apagado
    }
