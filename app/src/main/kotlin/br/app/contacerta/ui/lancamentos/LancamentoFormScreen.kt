package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.lancamento.ErroCampo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.components.CampoData
import br.app.contacerta.ui.components.CampoMoeda
import br.app.contacerta.ui.components.EstadoVazio

/** Formulário de lançamento (FR-001). [onConcluir] recebe a mensagem de confirmação. */
@Composable
fun LancamentoFormScreen(
    onConcluir: (String?) -> Unit,
    viewModel: LancamentoFormViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalResources.current
    val ciclo = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, ciclo) {
        // Só consome o "Salvo" com a tela em primeiro plano: fora dele, o evento espera em vez de se perder.
        ciclo.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.eventos.collect { if (it is EventoForm.Salvo) onConcluir(contexto.getString(R.string.salvo)) }
        }
    }
    LancamentoFormConteudo(
        estado = estado,
        acoes =
            AcoesForm(
                onTipo = viewModel::onTipo,
                onData = viewModel::onData,
                onConta = viewModel::onConta,
                onContaDestino = viewModel::onContaDestino,
                onDescricao = viewModel::onDescricao,
                onCategoria = viewModel::onCategoria,
                onSubcategoria = viewModel::onSubcategoria,
                onGrupo = viewModel::onGrupo,
                onValor = viewModel::onValor,
                onObservacao = viewModel::onObservacao,
                onSalvar = viewModel::salvar,
                onVoltar = { onConcluir(null) },
            ),
    )
}

/** Callbacks do formulário agrupados. */
data class AcoesForm(
    val onTipo: (TipoLancamento) -> Unit = {},
    val onData: (kotlinx.datetime.LocalDate) -> Unit = {},
    val onConta: (String) -> Unit = {},
    val onContaDestino: (String) -> Unit = {},
    val onDescricao: (String) -> Unit = {},
    val onCategoria: (String) -> Unit = {},
    val onSubcategoria: (String?) -> Unit = {},
    val onGrupo: (String) -> Unit = {},
    val onValor: (String) -> Unit = {},
    val onObservacao: (String) -> Unit = {},
    val onSalvar: () -> Unit = {},
    val onVoltar: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LancamentoFormConteudo(
    estado: FormUiState,
    acoes: AcoesForm,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (estado.editando) R.string.editar_lancamento else R.string.novo_lancamento))
                },
                navigationIcon = {
                    IconButton(onClick = acoes.onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
            )
        },
    ) { padding ->
        val indisponivel = estado.indisponivel
        if (indisponivel != null) {
            EstadoVazio(
                titulo =
                    stringResource(
                        if (indisponivel == Indisponivel.VARIOS_VALORES) R.string.erro_varios_valores else R.string.erro_nao_encontrado,
                    ),
                texto = "",
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }
        if (estado.carregando) return@Scaffold
        val f = estado.form
        val erro = { campo: CampoLancamento -> estado.erros[campo]?.let { mensagemErro(it) } }
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tipos = listOf(TipoLancamento.ENTRADA, TipoLancamento.SAIDA, TipoLancamento.TRANSFERENCIA)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                tipos.forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = f.tipo == t,
                        onClick = { acoes.onTipo(t) },
                        shape = SegmentedButtonDefaults.itemShape(i, tipos.size),
                    ) { Text(stringResource(rotuloTipo(t))) }
                }
            }
            CampoData(
                f.data,
                acoes.onData,
                stringResource(R.string.campo_data),
                erro(CampoLancamento.DATA)?.let {
                    stringResource(it)
                },
            )
            val transferencia = f.tipo == TipoLancamento.TRANSFERENCIA
            Seletor(
                rotulo = stringResource(if (transferencia) R.string.campo_conta_origem else R.string.campo_conta),
                opcoes = estado.contas.map { it.id to it.nome },
                selecionado = f.contaId,
                erro = erro(CampoLancamento.CONTA)?.let { stringResource(it) },
                onSelecionar = acoes.onConta,
                tag = TagsFormulario.CONTA,
            )
            if (transferencia) {
                Seletor(
                    rotulo = stringResource(R.string.campo_conta_destino),
                    opcoes = estado.contas.map { it.id to it.nome },
                    selecionado = f.contaDestinoId,
                    erro = erro(CampoLancamento.CONTA_DESTINO)?.let { stringResource(it) },
                    onSelecionar = acoes.onContaDestino,
                    tag = TagsFormulario.CONTA_DESTINO,
                )
            }
            OutlinedTextField(
                value = f.descricao,
                onValueChange = { acoes.onDescricao(it.take(Lancamento.DESCRICAO_MAX + 1)) },
                label = { Text(stringResource(R.string.campo_descricao)) },
                isError = estado.erros.containsKey(CampoLancamento.DESCRICAO),
                supportingText = erro(CampoLancamento.DESCRICAO)?.let { { Text(stringResource(it)) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag(TagsFormulario.DESCRICAO),
            )
            Seletor(
                rotulo = stringResource(R.string.campo_categoria),
                opcoes = estado.categorias.map { it.id to it.nome },
                selecionado = f.categoriaId,
                erro = erro(CampoLancamento.CATEGORIA)?.let { stringResource(it) },
                onSelecionar = acoes.onCategoria,
                tag = TagsFormulario.CATEGORIA,
            )
            if (estado.sugestaoAplicada) {
                Text(
                    stringResource(R.string.sugestao_aplicada),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (estado.subcategorias.isNotEmpty()) {
                val nenhuma = stringResource(R.string.nenhuma)
                Seletor(
                    rotulo = stringResource(R.string.campo_subcategoria),
                    opcoes = listOf("" to nenhuma) + estado.subcategorias.map { it.id to it.nome },
                    selecionado = f.subcategoriaId ?: "",
                    erro = erro(CampoLancamento.SUBCATEGORIA)?.let { stringResource(it) },
                    onSelecionar = { acoes.onSubcategoria(it.ifEmpty { null }) },
                    tag = TagsFormulario.SUBCATEGORIA,
                )
            }
            CampoMoeda(
                texto = f.valorTexto,
                onTextoChange = acoes.onValor,
                rotulo = stringResource(R.string.campo_valor),
                erro = erro(CampoLancamento.VALOR)?.let { stringResource(it) },
                modifier = Modifier.testTag(TagsFormulario.VALOR),
            )
            Seletor(
                rotulo = stringResource(R.string.campo_grupo),
                opcoes = estado.grupos.map { it.id to it.nome },
                selecionado = f.grupoId,
                erro = erro(CampoLancamento.GRUPO)?.let { stringResource(it) },
                onSelecionar = acoes.onGrupo,
                tag = TagsFormulario.GRUPO,
            )
            OutlinedTextField(
                value = f.observacao,
                onValueChange = acoes.onObservacao,
                label = { Text(stringResource(R.string.campo_observacao)) },
                isError = estado.erros.containsKey(CampoLancamento.OBSERVACAO),
                supportingText = erro(CampoLancamento.OBSERVACAO)?.let { { Text(stringResource(it)) } },
                modifier = Modifier.fillMaxWidth(),
            )
            if (estado.falhaGravacao) {
                Text(
                    stringResource(R.string.erro_gravacao),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                )
            }
            Button(
                onClick = acoes.onSalvar,
                enabled = !estado.salvando,
                modifier = Modifier.fillMaxWidth().testTag(TagsFormulario.SALVAR),
            ) {
                Text(stringResource(R.string.salvar))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Seletor(
    rotulo: String,
    opcoes: List<Pair<String, String>>,
    selecionado: String?,
    erro: String?,
    onSelecionar: (String) -> Unit,
    tag: String,
) {
    var aberto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = aberto, onExpandedChange = { aberto = it }) {
        OutlinedTextField(
            value = opcoes.firstOrNull { it.first == selecionado }?.second.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(rotulo) },
            isError = erro != null,
            supportingText = erro?.let { { Text(it) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = aberto) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .testTag(tag),
        )
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }, modifier = Modifier.exposedDropdownSize()) {
            opcoes.forEach { (id, nome) ->
                DropdownMenuItem(
                    text = { Text(nome) },
                    onClick = {
                        aberto = false
                        onSelecionar(id)
                    },
                    modifier = Modifier.testTag("$tag:$id"),
                )
            }
        }
    }
}

/** Identificadores estáveis dos campos para testes de UI (independentes do texto exibido). */
object TagsFormulario {
    const val CONTA = "form_conta"
    const val CONTA_DESTINO = "form_conta_destino"
    const val DESCRICAO = "form_descricao"
    const val CATEGORIA = "form_categoria"
    const val SUBCATEGORIA = "form_subcategoria"
    const val VALOR = "form_valor"
    const val GRUPO = "form_grupo"
    const val SALVAR = "form_salvar"
}

private fun rotuloTipo(t: TipoLancamento) =
    when (t) {
        TipoLancamento.ENTRADA -> R.string.tipo_entrada
        TipoLancamento.TRANSFERENCIA -> R.string.tipo_transferencia
        else -> R.string.tipo_saida
    }

private fun mensagemErro(e: ErroCampo): Int =
    when (e) {
        ErroCampo.OBRIGATORIO -> R.string.erro_obrigatorio
        ErroCampo.TEXTO_LONGO -> R.string.erro_texto_longo
        ErroCampo.VALOR_ZERO -> R.string.erro_valor_zero
        ErroCampo.VALOR_INVALIDO -> R.string.erro_valor_invalido
        ErroCampo.VALOR_ACIMA_LIMITE -> R.string.erro_valor_limite
        ErroCampo.CONTA_ARQUIVADA -> R.string.erro_conta_arquivada
        ErroCampo.MESMA_CONTA -> R.string.erro_mesma_conta
        ErroCampo.SUBCATEGORIA_INVALIDA -> R.string.erro_subcategoria
        ErroCampo.CATEGORIA_INCOMPATIVEL -> R.string.erro_categoria_incompativel
    }
