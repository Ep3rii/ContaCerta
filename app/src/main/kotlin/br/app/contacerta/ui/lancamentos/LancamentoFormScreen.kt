package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Regra503020
import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.lancamento.ErroCampo
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.cadastros.rotulo
import br.app.contacerta.ui.components.CampoValorDestaque
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.LinhaData
import br.app.contacerta.ui.components.LinhaSelecao
import br.app.contacerta.ui.components.LinhaTexto
import br.app.contacerta.ui.components.LinhaUnica
import br.app.contacerta.ui.theme.LocalCoresFinanceiras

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

/** Formulário sem ViewModel (usado nos screenshots). "Salvar" fica fixo embaixo, acima do teclado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LancamentoFormConteudo(
    estado: FormUiState,
    acoes: AcoesForm,
) {
    val disponivel = !estado.carregando && estado.indisponivel == null
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.editando) R.string.form_titulo_editar else R.string.form_titulo_nova)) },
                navigationIcon = {
                    IconButton(onClick = acoes.onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
            )
        },
        bottomBar = { if (disponivel) BotaoSalvar(estado, acoes.onSalvar) },
    ) { padding ->
        estado.indisponivel?.let {
            EstadoVazio(
                titulo =
                    stringResource(
                        if (it ==
                            Indisponivel.VARIOS_VALORES
                        ) {
                            R.string.erro_varios_valores
                        } else {
                            R.string.erro_nao_encontrado
                        },
                    ),
                texto = "",
                modifier = Modifier.padding(padding),
            )
        }
        if (!disponivel) return@Scaffold
        val f = estado.form
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SeletorTipo(f.tipo, acoes.onTipo)
            CampoValorDestaque(
                texto = f.valorTexto,
                onTextoChange = acoes.onValor,
                rotulo = stringResource(R.string.campo_valor),
                erro = estado.erro(CampoLancamento.VALOR),
                cor = corTipo(f.tipo),
                modifier = Modifier.testTag(TagsFormulario.VALOR),
            )
            Cartao(Modifier.fillMaxWidth()) { Linhas(estado, acoes) }
            if (f.tipo == TipoLancamento.SAIDA) AtalhosRegra(estado.grupos, f.grupoId, acoes.onGrupo)
            Text(
                stringResource(R.string.form_salvo_no_aparelho),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FormUiState.erro(campo: CampoLancamento): String? = erros[campo]?.let { stringResource(mensagemErro(it)) }

@Composable
private fun BotaoSalvar(
    estado: FormUiState,
    onSalvar: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        if (estado.falhaGravacao) {
            Text(
                stringResource(R.string.erro_gravacao),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
        Button(
            onClick = onSalvar,
            enabled = !estado.salvando,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(TagsFormulario.SALVAR),
        ) {
            val texto =
                when (estado.form.tipo) {
                    TipoLancamento.ENTRADA -> R.string.form_salvar_entrada
                    TipoLancamento.TRANSFERENCIA -> R.string.form_salvar_transferencia
                    else -> R.string.form_salvar_saida
                }
            Text(stringResource(texto))
        }
    }
}

@Composable
private fun corTipo(tipo: TipoLancamento): Color {
    val cores = LocalCoresFinanceiras.current
    return when (tipo) {
        TipoLancamento.ENTRADA -> cores.entrada
        TipoLancamento.TRANSFERENCIA -> cores.transferencia
        else -> cores.saida
    }
}

@Composable
private fun SeletorTipo(
    atual: TipoLancamento,
    onTipo: (TipoLancamento) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().background(c.surfaceContainerHighest, MaterialTheme.shapes.medium).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(TipoLancamento.ENTRADA, TipoLancamento.SAIDA, TipoLancamento.TRANSFERENCIA).forEach { t ->
            val ativo = t == atual
            Box(
                Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .background(if (ativo) c.surfaceContainerLowest else Color.Transparent)
                    .selectable(selected = ativo, role = Role.Tab) { onTipo(t) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                val cor = if (ativo) corTipo(t) else c.onSurfaceVariant
                LinhaUnica(stringResource(rotuloTipo(t)), MaterialTheme.typography.labelLarge.copy(color = cor))
            }
        }
    }
}

@Composable
private fun Linhas(
    estado: FormUiState,
    acoes: AcoesForm,
) {
    val f = estado.form
    val contas = estado.contas.map { it.id to it.nome }
    val divisor = @Composable { HorizontalDivider(Modifier.padding(horizontal = 16.dp)) }
    LinhaTexto(
        rotulo = stringResource(R.string.campo_descricao),
        texto = f.descricao,
        onTextoChange = { acoes.onDescricao(it.take(Lancamento.DESCRICAO_MAX + 1)) },
        erro = estado.erro(CampoLancamento.DESCRICAO),
        modifier = Modifier.testTag(TagsFormulario.DESCRICAO),
    )
    divisor()
    if (f.tipo == TipoLancamento.TRANSFERENCIA) {
        LinhaSelecao(
            stringResource(R.string.form_de),
            contas,
            f.contaId,
            estado.erro(CampoLancamento.CONTA),
            acoes.onConta,
            TagsFormulario.CONTA,
        )
        divisor()
        LinhaSelecao(
            stringResource(R.string.form_para),
            contas,
            f.contaDestinoId,
            estado.erro(CampoLancamento.CONTA_DESTINO),
            acoes.onContaDestino,
            TagsFormulario.CONTA_DESTINO,
        )
        divisor()
        LinhasCategoria(estado, acoes, divisor)
    } else {
        LinhasCategoria(estado, acoes, divisor)
        LinhaSelecao(
            stringResource(R.string.campo_conta),
            contas,
            f.contaId,
            estado.erro(CampoLancamento.CONTA),
            acoes.onConta,
            TagsFormulario.CONTA,
        )
        divisor()
    }
    LinhaData(stringResource(R.string.campo_data), f.data, estado.erro(CampoLancamento.DATA), acoes.onData)
    divisor()
    LinhaSelecao(
        stringResource(R.string.campo_grupo),
        estado.grupos.map { it.id to it.nome },
        f.grupoId,
        estado.erro(CampoLancamento.GRUPO),
        acoes.onGrupo,
        TagsFormulario.GRUPO,
    )
    divisor()
    LinhaTexto(
        rotulo = stringResource(R.string.campo_observacao),
        texto = f.observacao,
        onTextoChange = acoes.onObservacao,
        erro = estado.erro(CampoLancamento.OBSERVACAO),
        umaLinha = false,
    )
}

@Composable
private fun LinhasCategoria(
    estado: FormUiState,
    acoes: AcoesForm,
    divisor: @Composable () -> Unit,
) {
    val f = estado.form
    LinhaSelecao(
        stringResource(R.string.campo_categoria),
        estado.categorias.map { it.id to it.nome },
        f.categoriaId,
        estado.erro(CampoLancamento.CATEGORIA),
        acoes.onCategoria,
        TagsFormulario.CATEGORIA,
    )
    if (estado.sugestaoAplicada) {
        Text(
            stringResource(R.string.sugestao_aplicada),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    divisor()
    if (estado.subcategorias.isNotEmpty()) {
        LinhaSelecao(
            stringResource(R.string.form_subcategoria),
            listOf("" to stringResource(R.string.nenhuma)) + estado.subcategorias.map { it.id to it.nome },
            f.subcategoriaId ?: "",
            estado.erro(CampoLancamento.SUBCATEGORIA),
            { acoes.onSubcategoria(it.ifEmpty { null }) },
            TagsFormulario.SUBCATEGORIA,
        )
        divisor()
    }
}

/**
 * Atalhos para a faixa da regra 50/30/20: cada um escolhe o primeiro grupo da faixa. Os grupos fora da regra
 * continuam na linha "Grupo".
 */
@Composable
private fun AtalhosRegra(
    grupos: List<Grupo>,
    grupoId: String?,
    onGrupo: (String) -> Unit,
) {
    val porFaixa = Regra503020.FAIXAS.mapNotNull { faixa -> grupos.firstOrNull { it.faixa == faixa }?.let { faixa to it.id } }
    if (porFaixa.isEmpty()) return
    val atual = grupos.firstOrNull { it.id == grupoId }?.faixa
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.form_regra), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            porFaixa.forEach { (faixa, id) ->
                val ativo = faixa == atual
                Surface(
                    selected = ativo,
                    // Tocar na faixa já escolhida mantém o grupo: pode ser outro da mesma faixa.
                    onClick = { if (!ativo) onGrupo(id) },
                    shape = CircleShape,
                    color = if (ativo) c.secondary else c.surfaceContainerLowest,
                    contentColor = if (ativo) c.onSecondary else c.onSurface,
                    border = BorderStroke(1.dp, if (ativo) c.secondary else c.outlineVariant),
                    modifier = Modifier.weight(1f).semantics { role = Role.RadioButton }.testTag(TagsFormulario.faixa(faixa)),
                ) {
                    Box(Modifier.heightIn(min = 40.dp).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                        LinhaUnica(stringResource(faixa.rotulo()), MaterialTheme.typography.labelLarge)
                    }
                }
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

    fun faixa(f: FaixaRegra) = "form_faixa_${f.name}"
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
