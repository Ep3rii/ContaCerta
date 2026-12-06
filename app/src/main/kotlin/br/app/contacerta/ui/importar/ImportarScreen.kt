package br.app.contacerta.ui.importar

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.importacao.ImportacaoRegistrada
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.importacao.ResumoImportacao
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Identificadores da tela de importação para testes de UI. */
object TagsImportar {
    const val ESCOLHER = "importar_escolher"
    const val ACRESCENTAR = "importar_modo_acrescentar"
    const val SUBSTITUIR = "importar_modo_substituir"
    const val CONFIRMAR = "importar_confirmar"
    const val CANCELAR = "importar_cancelar"
    const val DESFAZER = "importar_desfazer"
    const val RESUMO = "importar_resumo"
    const val CONCLUIDA = "importar_concluida"
}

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
@OptIn(ExperimentalMaterial3Api::class)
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.importar_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        ImportarConteudo(
            estado = estado,
            acoes =
                AcoesImportar(
                    escolherArquivo = { seletor.launch(TIPOS_ACEITOS) },
                    escolherModo = viewModel::escolherModo,
                    cancelar = viewModel::cancelar,
                    importar = viewModel::importar,
                    voltarDaConfirmacao = viewModel::voltarDaConfirmacao,
                    recomecar = viewModel::recomecar,
                    pedirDesfazer = viewModel::pedirDesfazer,
                    confirmarDesfazer = viewModel::confirmarDesfazer,
                    cancelarDesfazer = viewModel::cancelarDesfazer,
                ),
            modifier = Modifier.padding(padding),
        )
    }
}

/** Ações da tela de importação (permitem montar o conteúdo sem ViewModel nos testes de screenshot). */
data class AcoesImportar(
    val escolherArquivo: () -> Unit = {},
    val escolherModo: (ModoImportacao) -> Unit = {},
    val cancelar: () -> Unit = {},
    val importar: () -> Unit = {},
    val voltarDaConfirmacao: () -> Unit = {},
    val recomecar: () -> Unit = {},
    val pedirDesfazer: () -> Unit = {},
    val confirmarDesfazer: () -> Unit = {},
    val cancelarDesfazer: () -> Unit = {},
)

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
            is EtapaImportacao.Lendo ->
                Progresso(
                    stringResource(R.string.importar_lendo),
                    pluralStringResource(R.plurals.importar_linhas_lidas, e.linhasLidas, e.linhasLidas),
                    acoes.cancelar,
                )
            is EtapaImportacao.Resumo -> Resumo(e, acoes)
            EtapaImportacao.Gravando -> Progresso(stringResource(R.string.importar_gravando), null, null)
            is EtapaImportacao.Concluida -> Concluida(e.importados, acoes)
            is EtapaImportacao.Erro -> Erro(e.tipo, acoes)
        }
    }
    if (estado.confirmandoDesfazer && estado.desfazivel != null) {
        AlertDialog(
            onDismissRequest = acoes.cancelarDesfazer,
            title = { Text(stringResource(R.string.importar_desfazer_titulo)) },
            text = {
                Text(pluralStringResource(R.plurals.importar_desfazer_texto, estado.desfazivel.importados, estado.desfazivel.importados))
            },
            confirmButton = { TextButton(onClick = acoes.confirmarDesfazer) { Text(stringResource(R.string.importar_desfazer)) } },
            dismissButton = { TextButton(onClick = acoes.cancelarDesfazer) { Text(stringResource(R.string.cancelar)) } },
        )
    }
}

@Composable
private fun Inicio(
    desfazivel: ImportacaoRegistrada?,
    acoes: AcoesImportar,
) {
    Text(stringResource(R.string.importar_texto), style = MaterialTheme.typography.bodyLarge)
    Button(onClick = acoes.escolherArquivo, modifier = Modifier.fillMaxWidth().testTag(TagsImportar.ESCOLHER)) {
        Text(stringResource(R.string.importar_escolher))
    }
    if (desfazivel != null) {
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.importar_ultima, desfazivel.nomeArquivo, dataHora(desfazivel.iniciadaEm)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    pluralStringResource(R.plurals.importar_concluida, desfazivel.importados, desfazivel.importados),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(onClick = acoes.pedirDesfazer, modifier = Modifier.testTag(TagsImportar.DESFAZER)) {
                    Text(stringResource(R.string.importar_desfazer))
                }
            }
        }
    }
}

@Composable
private fun EscolhaDeModo(
    nomeArquivo: String,
    acoes: AcoesImportar,
) {
    Titulo(stringResource(R.string.importar_modo_titulo))
    Text(stringResource(R.string.importar_modo_texto, nomeArquivo))
    OpcaoModo(R.string.importar_acrescentar, R.string.importar_acrescentar_desc, TagsImportar.ACRESCENTAR) {
        acoes.escolherModo(ModoImportacao.ACRESCENTAR)
    }
    OpcaoModo(R.string.importar_substituir, R.string.importar_substituir_desc, TagsImportar.SUBSTITUIR) {
        acoes.escolherModo(ModoImportacao.SUBSTITUIR)
    }
    TextButton(onClick = acoes.cancelar, modifier = Modifier.testTag(TagsImportar.CANCELAR)) { Text(stringResource(R.string.cancelar)) }
}

@Composable
private fun OpcaoModo(
    titulo: Int,
    descricao: Int,
    tag: String,
    onEscolher: () -> Unit,
) {
    Card(Modifier.fillMaxWidth().selectable(selected = false, role = Role.RadioButton, onClick = onEscolher).testTag(tag)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RadioButton(selected = false, onClick = null)
            Column(Modifier.weight(1f)) {
                Text(stringResource(titulo), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(descricao), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Progresso(
    titulo: String,
    detalhe: String?,
    onCancelar: (() -> Unit)?,
) {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator()
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        detalhe?.let { Text(it) }
        onCancelar?.let {
            TextButton(onClick = it, modifier = Modifier.testTag(TagsImportar.CANCELAR)) { Text(stringResource(R.string.cancelar)) }
        }
    }
}

@Composable
private fun Resumo(
    etapa: EtapaImportacao.Resumo,
    acoes: AcoesImportar,
) {
    val plano = etapa.plano
    val r = plano.resumo
    Titulo(stringResource(R.string.importar_resumo_titulo, plano.nomeArquivo))
    Text(
        stringResource(
            if (plano.modo ==
                ModoImportacao.SUBSTITUIR
            ) {
                R.string.importar_modo_substituir_info
            } else {
                R.string.importar_modo_acrescentar_info
            },
        ),
        style = MaterialTheme.typography.bodySmall,
    )
    OutlinedCard(Modifier.fillMaxWidth().testTag(TagsImportar.RESUMO)) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Numero(R.string.importar_a_importar, r.importados, destaque = true)
            if (plano.modo == ModoImportacao.ACRESCENTAR) Numero(R.string.importar_duplicados, r.duplicados)
            Numero(R.string.importar_sem_data, r.semData)
            Numero(R.string.importar_sem_valor, r.semValor)
            if (r.invalidas > 0) Numero(R.string.importar_invalidas, r.invalidas)
        }
    }
    Listas(r)
    if (r.importados == 0) Text(stringResource(R.string.importar_nada), style = MaterialTheme.typography.bodyMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = acoes.cancelar, modifier = Modifier.weight(1f).testTag(TagsImportar.CANCELAR)) {
            Text(stringResource(R.string.cancelar))
        }
        Button(onClick = acoes.importar, enabled = r.importados > 0, modifier = Modifier.weight(1f).testTag(TagsImportar.CONFIRMAR)) {
            Text(stringResource(R.string.importar_confirmar))
        }
    }
    if (etapa.confirmandoSubstituir) {
        AlertDialog(
            onDismissRequest = acoes.voltarDaConfirmacao,
            title = { Text(stringResource(R.string.importar_substituir_confirmacao_titulo)) },
            text = { Text(pluralStringResource(R.plurals.importar_substituir_confirmacao_texto, r.importados, r.importados)) },
            confirmButton = {
                TextButton(
                    onClick = acoes.importar,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.importar_substituir)) }
            },
            dismissButton = { TextButton(onClick = acoes.voltarDaConfirmacao) { Text(stringResource(R.string.cancelar)) } },
        )
    }
}

@Composable
private fun Numero(
    rotulo: Int,
    valor: Int,
    destaque: Boolean = false,
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        val estilo = if (destaque) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
        Text(stringResource(rotulo), style = estilo, modifier = Modifier.weight(1f))
        Text(valor.toString(), style = estilo)
    }
}

@Composable
private fun Listas(r: ResumoImportacao) {
    val itens =
        listOfNotNull(
            r.abasLidas.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.importar_abas_lidas, it.joinToString(", ")) },
            r.abasIgnoradas.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.importar_abas_ignoradas, it.joinToString(", ")) },
            r.contasCriadas.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.importar_contas_criadas, it.joinToString(", ")) },
            r.categoriasCriadas.takeIf {
                it.isNotEmpty()
            }?.let { stringResource(R.string.importar_categorias_criadas, it.joinToString(", ")) },
            r.subcategoriasCriadas.takeIf {
                it.isNotEmpty()
            }?.let { stringResource(R.string.importar_subcategorias_criadas, it.joinToString(", ")) },
            r.gruposCriados.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.importar_grupos_criados, it.joinToString(", ")) },
        )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itens.forEachIndexed { i, texto ->
            if (i > 0) HorizontalDivider()
            Text(texto, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Concluida(
    importados: Int,
    acoes: AcoesImportar,
) {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp).testTag(TagsImportar.CONCLUIDA),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
        Text(
            pluralStringResource(R.plurals.importar_concluida, importados, importados),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        OutlinedButton(onClick = acoes.recomecar) { Text(stringResource(R.string.importar_outra)) }
    }
}

@Composable
private fun Erro(
    tipo: ErroImportacao,
    acoes: AcoesImportar,
) {
    Column(
        Modifier.fillMaxWidth().padding(top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
        val titulo =
            when (tipo) {
                ErroImportacao.FORMATO -> R.string.importar_erro_formato_titulo
                ErroImportacao.SEM_ABAS -> R.string.importar_erro_sem_abas_titulo
                ErroImportacao.GRAVACAO -> R.string.importar_titulo
            }
        Text(stringResource(titulo), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        val texto = if (tipo == ErroImportacao.GRAVACAO) R.string.importar_erro_gravacao else R.string.importar_erro_formato_texto
        Text(
            stringResource(texto),
            style = MaterialTheme.typography.bodyMedium,
            modifier =
                Modifier.semantics {
                    liveRegion =
                        LiveRegionMode.Polite
                },
        )
        Button(onClick = acoes.escolherArquivo, modifier = Modifier.testTag(TagsImportar.ESCOLHER)) {
            Text(stringResource(R.string.importar_escolher))
        }
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
}

/** Data e hora locais no formato `dd/mm/aaaa hh:mm`. */
private fun dataHora(epochMs: Long): String {
    val t = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${DataBr.formatar(t.date)} %02d:%02d".format(t.hour, t.minute)
}
