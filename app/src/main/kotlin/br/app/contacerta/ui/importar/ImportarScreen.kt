package br.app.contacerta.ui.importar

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.importacao.ImportacaoRegistrada
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.ui.components.AcaoJanela
import br.app.contacerta.ui.components.BotaoContorno
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.BotaoTexto
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.CartaoOpcao
import br.app.contacerta.ui.components.EtapaEmAndamento
import br.app.contacerta.ui.components.Janela
import br.app.contacerta.ui.components.TelaComTitulo
import br.app.contacerta.ui.components.TextoApoio
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TituloTela
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Tipos de arquivo oferecidos no seletor do Android (.xlsx, .xls e .csv; alguns apps de arquivos usam tipos genéricos). */
private val TIPOS_ACEITOS =
    arrayOf(
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.ms-excel",
        "text/csv",
        "text/comma-separated-values",
        "text/plain",
        "application/octet-stream",
    )

/** Importação de planilhas (US4): escolher arquivo, resumo, confirmar e desfazer a última importação. */
@Composable
fun ImportarScreen(
    onVoltar: () -> Unit,
    viewModel: ImportarViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val seletor =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { viewModel.escolher(it.toString()) } }
    val snackbar = remember { SnackbarHostState() }
    val recursos = LocalResources.current
    LaunchedEffect(estado.aviso) {
        val aviso = estado.aviso ?: return@LaunchedEffect
        val texto = if (aviso == AvisoImportacao.DESFEITA) R.string.importar_desfeita else R.string.importar_desfazer_erro
        snackbar.showSnackbar(recursos.getString(texto))
        viewModel.avisoMostrado()
    }
    TelaComTitulo(stringResource(R.string.importar_titulo), onVoltar, avisos = snackbar) {
        ImportarConteudo(
            estado = estado,
            acoes =
                AcoesImportar(
                    escolherArquivo = { seletor.launch(TIPOS_ACEITOS) },
                    escolherModo = viewModel::escolherModo,
                    cancelar = viewModel::cancelar,
                    importar = viewModel::importar,
                    voltarDaConfirmacao = viewModel::voltarDaConfirmacao,
                    recomecar = viewModel::cancelar,
                    pedirDesfazer = { viewModel.mostrarDesfazer(true) },
                    confirmarDesfazer = viewModel::confirmarDesfazer,
                    cancelarDesfazer = { viewModel.mostrarDesfazer(false) },
                    editarMapa = viewModel::editarMapa,
                    confirmarMapa = viewModel::confirmarMapa,
                    ajustarColunas = viewModel::ajustarColunas,
                    corrigir = viewModel::corrigir,
                ),
            modifier = Modifier,
        )
    }
}

/** Conteúdo sem estado da importação. */
@Composable
fun ImportarConteudo(
    estado: ImportarUiState,
    acoes: AcoesImportar,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (val e = estado.etapa) {
            EtapaImportacao.Inicio -> Inicio(estado.desfazivel, acoes)
            is EtapaImportacao.EscolhendoModo -> EscolhaDeModo(e.nomeArquivo, acoes)
            is EtapaImportacao.Mapeando -> AjusteDeColunas(e, acoes)
            is EtapaImportacao.Lendo ->
                Progresso(
                    stringResource(R.string.importar_lendo),
                    pluralStringResource(R.plurals.importar_linhas_lidas, e.linhasLidas, e.linhasLidas),
                    acoes.cancelar,
                )
            is EtapaImportacao.Resumo -> ResumoDaImportacao(e, acoes)
            EtapaImportacao.Gravando -> Progresso(stringResource(R.string.importar_gravando), null, null)
            is EtapaImportacao.Concluida -> ImportacaoConcluida(e.importados, acoes)
            is EtapaImportacao.Erro -> ErroDaImportacao(e.tipo, acoes)
        }
    }
    if (estado.confirmandoDesfazer && estado.desfazivel != null) {
        Janela(
            stringResource(R.string.importar_desfazer_titulo),
            acoes.cancelarDesfazer,
            AcaoJanela(stringResource(R.string.importar_desfazer), acoes.confirmarDesfazer),
        ) {
            TextoCorpo(pluralStringResource(R.plurals.importar_desfazer_texto, estado.desfazivel.importados, estado.desfazivel.importados))
        }
    }
}

@Composable
private fun Inicio(
    desfazivel: ImportacaoRegistrada?,
    acoes: AcoesImportar,
) {
    TextoCorpo(stringResource(R.string.importar_texto))
    BotaoPrincipal(stringResource(R.string.importar_escolher), acoes.escolherArquivo, Modifier.testTag(TagsImportar.ESCOLHER))
    if (desfazivel != null) {
        Cartao(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextoCorpo(stringResource(R.string.importar_ultima, desfazivel.nomeArquivo, dataHora(desfazivel.iniciadaEm)))
                TextoApoio(pluralStringResource(R.plurals.importar_concluida, desfazivel.importados, desfazivel.importados))
                BotaoContorno(stringResource(R.string.importar_desfazer), acoes.pedirDesfazer, Modifier.testTag(TagsImportar.DESFAZER))
            }
        }
    }
}

@Composable
private fun EscolhaDeModo(
    nomeArquivo: String,
    acoes: AcoesImportar,
) {
    TituloTela(stringResource(R.string.importar_modo_titulo))
    TextoCorpo(stringResource(R.string.importar_modo_texto, nomeArquivo))
    CartaoOpcao(
        stringResource(R.string.importar_acrescentar),
        stringResource(R.string.importar_acrescentar_desc),
        { acoes.escolherModo(ModoImportacao.ACRESCENTAR) },
        Modifier.testTag(TagsImportar.ACRESCENTAR),
    )
    CartaoOpcao(
        stringResource(R.string.importar_substituir),
        stringResource(R.string.importar_substituir_desc),
        { acoes.escolherModo(ModoImportacao.SUBSTITUIR) },
        Modifier.testTag(TagsImportar.SUBSTITUIR),
    )
    BotaoTexto(stringResource(R.string.cancelar), acoes.cancelar, Modifier.testTag(TagsImportar.CANCELAR))
}

@Composable
private fun Progresso(
    titulo: String,
    detalhe: String?,
    onCancelar: (() -> Unit)?,
) {
    EtapaEmAndamento(titulo, detalhe, Modifier.padding(top = 48.dp)) {
        onCancelar?.let { BotaoTexto(stringResource(R.string.cancelar), it, Modifier.testTag(TagsImportar.CANCELAR)) }
    }
}

/** Data e hora locais no formato `dd/mm/aaaa hh:mm`. */
private fun dataHora(epochMs: Long): String {
    val t = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${DataBr.formatar(t.date)} %02d:%02d".format(t.hour, t.minute)
}
