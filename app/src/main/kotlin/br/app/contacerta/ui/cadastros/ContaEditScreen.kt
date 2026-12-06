package br.app.contacerta.ui.cadastros

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.ui.components.CampoMoeda
import br.app.contacerta.ui.components.SeletorOpcoes
import br.app.contacerta.ui.contas.ICONES_CONTA
import br.app.contacerta.ui.contas.PALETA_CONTAS
import br.app.contacerta.ui.contas.ROTULOS_ICONE
import br.app.contacerta.ui.contas.rotulo

/** Identificadores da edição de conta para testes de UI. */
object TagsContaEdit {
    const val NOME = "conta_nome"
    const val TIPO = "conta_tipo"
    const val SALDO = "conta_saldo"
    const val ARQUIVADA = "conta_arquivada"
    const val SALVAR = "conta_salvar"
    const val EXCLUIR = "conta_excluir"
}

/** Ações do formulário de conta. */
data class AcoesContaEdit(
    val alterar: ((ContaEditUiState) -> ContaEditUiState) -> Unit = {},
    val escolherTipo: (TipoConta) -> Unit = {},
    val salvar: () -> Unit = {},
    val pedirExclusao: () -> Unit = {},
)

/** Criar ou editar uma conta (FR-013): nome, tipo, saldo inicial, cor, ícone, arquivar e excluir com destino. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContaEditScreen(
    onConcluir: () -> Unit,
    viewModel: ContaEditViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.concluido.collect { onConcluir() } }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (estado.novo) R.string.conta_nova_titulo else R.string.conta_editar_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onConcluir) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
                actions = {
                    if (!estado.novo) {
                        IconButton(onClick = viewModel::pedirExclusao, modifier = Modifier.testTag(TagsContaEdit.EXCLUIR)) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.excluir))
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (!estado.carregando) {
            ContaEditConteudo(
                estado,
                AcoesContaEdit(viewModel::alterar, viewModel::escolherTipo, viewModel::salvar, viewModel::pedirExclusao),
                Modifier.padding(padding),
            )
        }
    }
    estado.excluindo?.let { pedido ->
        ExcluirCadastroDialog(
            pedido,
            onExcluir = viewModel::excluir,
            onArquivar = viewModel::arquivar,
            onCancelar = viewModel::cancelarExclusao,
        )
    }
}

/** Formulário sem estado (usado também nos screenshots). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContaEditConteudo(
    estado: ContaEditUiState,
    acoes: AcoesContaEdit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val erroNome =
            when {
                ErroConta.NOME_OBRIGATORIO in estado.erros -> stringResource(R.string.erro_obrigatorio)
                ErroConta.NOME_LONGO in estado.erros -> stringResource(R.string.erro_texto_longo)
                ErroConta.NOME_DUPLICADO in estado.erros -> stringResource(R.string.erro_nome_duplicado)
                else -> null
            }
        OutlinedTextField(
            value = estado.nome,
            onValueChange = { t -> acoes.alterar { it.copy(nome = t.take(Conta.NOME_MAX + 1)) } },
            label = { Text(stringResource(R.string.conta_nome)) },
            isError = erroNome != null,
            supportingText = erroNome?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag(TagsContaEdit.NOME),
        )
        SeletorOpcoes(
            rotulo = stringResource(R.string.conta_tipo),
            opcoes = TipoConta.entries.map { it to stringResource(it.rotulo()) },
            selecionado = estado.tipo,
            onSelecionar = acoes.escolherTipo,
            tag = TagsContaEdit.TIPO,
            modifier = Modifier.fillMaxWidth(),
        )
        CampoMoeda(
            texto = estado.saldoTexto,
            onTextoChange = { t -> acoes.alterar { it.copy(saldoTexto = t) } },
            rotulo = stringResource(R.string.conta_saldo_inicial),
            erro = if (ErroConta.SALDO_INVALIDO in estado.erros) stringResource(R.string.erro_valor_invalido) else null,
            modifier = Modifier.testTag(TagsContaEdit.SALDO),
            permiteNegativo = true,
        )
        Text(stringResource(R.string.conta_cor), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PALETA_CONTAS.forEachIndexed { i, cor ->
                val escolhida = cor == estado.cor
                val descricao = stringResource(R.string.cor_numero, i + 1)
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(cor))
                        .border(if (escolhida) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        .selectable(selected = escolhida, role = Role.RadioButton) { acoes.alterar { it.copy(cor = cor) } }
                        .semantics { contentDescription = descricao },
                    contentAlignment = Alignment.Center,
                ) { if (escolhida) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White) }
            }
        }
        Text(stringResource(R.string.conta_icone), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ICONES_CONTA.forEach { (chave, icone) ->
                FilterChip(
                    selected = chave == estado.icone,
                    onClick = { acoes.alterar { it.copy(icone = chave) } },
                    label = { Icon(icone, contentDescription = ROTULOS_ICONE[chave]?.let { stringResource(it) }) },
                )
            }
        }
        if (!estado.novo) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.conta_arquivada), modifier = Modifier.weight(1f))
                Switch(
                    checked = estado.arquivada,
                    onCheckedChange = { v -> acoes.alterar { it.copy(arquivada = v) } },
                    modifier = Modifier.testTag(TagsContaEdit.ARQUIVADA),
                )
            }
        }
        if (ErroConta.GRAVACAO in estado.erros) {
            Text(stringResource(R.string.cadastro_erro_gravacao), color = MaterialTheme.colorScheme.error)
        }
        Button(onClick = acoes.salvar, modifier = Modifier.fillMaxWidth().testTag(TagsContaEdit.SALVAR)) {
            Text(stringResource(R.string.salvar))
        }
    }
}
