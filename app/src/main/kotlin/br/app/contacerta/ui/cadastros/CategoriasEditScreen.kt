package br.app.contacerta.ui.cadastros

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.repo.TipoCadastro
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.SeletorOpcoes

/** Identificadores das telas de categorias e grupos para testes de UI. */
object TagsCadastros {
    const val NOVA_CATEGORIA = "categorias_nova"
    const val NOVO_GRUPO = "grupos_novo"
    const val NOME = "cadastro_nome"
    const val TIPO = "cadastro_tipo"
    const val GRUPO_PADRAO = "cadastro_grupo_padrao"
    const val FAIXA = "cadastro_faixa"
    const val ARQUIVADO = "cadastro_arquivado"
    const val SALVAR = "cadastro_salvar"
    const val EXCLUIR = "cadastro_excluir"

    fun categoria(id: Id) = "categoria_$id"

    fun novaSubcategoria(categoriaId: Id) = "subcategoria_nova_$categoriaId"

    fun subcategoria(id: Id) = "subcategoria_$id"

    fun grupo(id: Id) = "grupo_$id"
}

/** Nome exibido do tipo de categoria. */
@StringRes
fun TipoCategoria.rotulo(): Int =
    when (this) {
        TipoCategoria.RECEITA -> R.string.tipo_categoria_receita
        TipoCategoria.DESPESA -> R.string.tipo_categoria_despesa
        TipoCategoria.TRANSFERENCIA -> R.string.tipo_categoria_transferencia
        TipoCategoria.AMBOS -> R.string.tipo_categoria_ambos
    }

/** Nome exibido da faixa da regra 50/30/20. */
@StringRes
fun FaixaRegra.rotulo(): Int =
    when (this) {
        FaixaRegra.NECESSIDADES -> R.string.faixa_necessidades
        FaixaRegra.DESEJOS -> R.string.faixa_desejos
        FaixaRegra.FUTURO -> R.string.faixa_futuro
        FaixaRegra.NENHUMA -> R.string.faixa_nenhuma
    }

/** Categorias e subcategorias (FR-014): tipo, grupo padrão (US5-4), arquivar e excluir com destino (US5-3). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriasEditScreen(
    onVoltar: () -> Unit,
    viewModel: CadastrosViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.categorias_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::novaCategoria, modifier = Modifier.testTag(TagsCadastros.NOVA_CATEGORIA)) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(stringResource(R.string.categorias_nova))
                    }
                },
            )
        },
    ) { padding ->
        CategoriasConteudo(
            estado,
            onEditar = viewModel::editarCategoria,
            onNovaSubcategoria = viewModel::novaSubcategoria,
            onEditarSubcategoria = viewModel::editarSubcategoria,
            modifier = Modifier.padding(padding),
        )
    }
    estado.categoria?.let { f ->
        CategoriaDialog(
            form = f,
            estado = estado,
            onAlterar = viewModel::alterarCategoria,
            onSalvar = viewModel::salvarCategoria,
            onExcluir = { f.id?.let { viewModel.pedirExclusao(TipoCadastro.CATEGORIA, it) } },
            onCancelar = viewModel::fecharFormularios,
        )
    }
    estado.subcategoria?.let { f ->
        SubcategoriaDialog(
            form = f,
            onAlterar = viewModel::alterarSubcategoria,
            onSalvar = viewModel::salvarSubcategoria,
            onExcluir = { f.id?.let { viewModel.pedirExclusao(TipoCadastro.SUBCATEGORIA, it) } },
            onCancelar = viewModel::fecharFormularios,
        )
    }
    estado.excluindo?.let { ex ->
        ExcluirCadastroDialog(
            ex.pedido,
            onExcluir = viewModel::excluir,
            onArquivar = viewModel::arquivar,
            onCancelar = viewModel::cancelarExclusao,
        )
    }
}

/** Lista de categorias com as subcategorias (sem estado; usada também nos screenshots). */
@Composable
fun CategoriasConteudo(
    estado: CadastrosUiState,
    onEditar: (Categoria) -> Unit,
    onNovaSubcategoria: (Id) -> Unit,
    onEditarSubcategoria: (Subcategoria) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grupos = estado.grupos.associate { it.id to it.nome }
    val subs = estado.subcategoriasPorCategoria
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (estado.erroGravacao) item { Text(stringResource(R.string.cadastro_erro_gravacao), color = MaterialTheme.colorScheme.error) }
        items(estado.categorias, key = { it.id }) { c ->
            Cartao(Modifier.fillMaxWidth()) {
                Column(Modifier.clickable { onEditar(c) }.padding(16.dp).testTag(TagsCadastros.categoria(c.id))) {
                    Text(c.nome, style = MaterialTheme.typography.titleMedium)
                    val detalhes =
                        listOfNotNull(
                            stringResource(c.tipo.rotulo()),
                            c.grupoPadraoId?.let { grupos[it] },
                            stringResource(R.string.contas_arquivada).takeIf { c.arquivada },
                        )
                    Text(detalhes.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider()
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    subs[c.id].orEmpty().forEach { s ->
                        Text(
                            if (s.arquivada) "${s.nome} (${stringResource(R.string.contas_arquivada)})" else s.nome,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier =
                                Modifier.fillMaxWidth().clickable {
                                    onEditarSubcategoria(s)
                                }.padding(vertical = 10.dp).testTag(TagsCadastros.subcategoria(s.id)),
                        )
                    }
                    TextButton(onClick = { onNovaSubcategoria(c.id) }, modifier = Modifier.testTag(TagsCadastros.novaSubcategoria(c.id))) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(stringResource(R.string.subcategoria_nova), modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoriaDialog(
    form: FormCategoria,
    estado: CadastrosUiState,
    onAlterar: ((FormCategoria) -> FormCategoria) -> Unit,
    onSalvar: () -> Unit,
    onExcluir: () -> Unit,
    onCancelar: () -> Unit,
) {
    val nenhum = stringResource(R.string.nenhuma)
    FormularioDialog(
        titulo = stringResource(if (form.id == null) R.string.categoria_nova_titulo else R.string.categoria_editar_titulo),
        nome = form.nome,
        erro = form.erro,
        onNome = { t -> onAlterar { it.copy(nome = t) } },
        arquivado = form.arquivada.takeIf { form.id != null },
        rotuloArquivado = stringResource(R.string.categoria_arquivada),
        onArquivado = { v -> onAlterar { it.copy(arquivada = v) } },
        onSalvar = onSalvar,
        onExcluir = onExcluir.takeIf { form.id != null },
        onCancelar = onCancelar,
    ) {
        SeletorOpcoes(
            rotulo = stringResource(R.string.categoria_tipo),
            opcoes = TipoCategoria.entries.map { it to stringResource(it.rotulo()) },
            selecionado = form.tipo,
            onSelecionar = { t -> onAlterar { it.copy(tipo = t) } },
            tag = TagsCadastros.TIPO,
        )
        SeletorOpcoes<Id?>(
            rotulo = stringResource(R.string.categoria_grupo_padrao),
            opcoes =
                listOf<Pair<Id?, String>>(null to nenhum) +
                    estado.grupos.filter { !it.arquivado || it.id == form.grupoPadraoId }.map { it.id to it.nome },
            selecionado = form.grupoPadraoId,
            onSelecionar = { g -> onAlterar { it.copy(grupoPadraoId = g) } },
            tag = TagsCadastros.GRUPO_PADRAO,
        )
    }
}

@Composable
private fun SubcategoriaDialog(
    form: FormSubcategoria,
    onAlterar: ((FormSubcategoria) -> FormSubcategoria) -> Unit,
    onSalvar: () -> Unit,
    onExcluir: () -> Unit,
    onCancelar: () -> Unit,
) {
    FormularioDialog(
        titulo = stringResource(if (form.id == null) R.string.subcategoria_nova else R.string.subcategoria_editar_titulo),
        nome = form.nome,
        erro = form.erro,
        onNome = { t -> onAlterar { it.copy(nome = t) } },
        arquivado = form.arquivada.takeIf { form.id != null },
        rotuloArquivado = stringResource(R.string.categoria_arquivada),
        onArquivado = { v -> onAlterar { it.copy(arquivada = v) } },
        onSalvar = onSalvar,
        onExcluir = onExcluir.takeIf { form.id != null },
        onCancelar = onCancelar,
    )
}

/** Diálogo comum dos cadastros: nome, campos extras, "arquivado", salvar, excluir e cancelar. */
@Composable
fun FormularioDialog(
    titulo: String,
    nome: String,
    erro: ErroCadastro?,
    onNome: (String) -> Unit,
    arquivado: Boolean?,
    rotuloArquivado: String,
    onArquivado: (Boolean) -> Unit,
    onSalvar: () -> Unit,
    onExcluir: (() -> Unit)?,
    onCancelar: () -> Unit,
    extras: @Composable () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val textoErro =
                    when (erro) {
                        ErroCadastro.NOME_OBRIGATORIO -> stringResource(R.string.erro_obrigatorio)
                        ErroCadastro.NOME_LONGO -> stringResource(R.string.erro_texto_longo)
                        ErroCadastro.NOME_DUPLICADO -> stringResource(R.string.erro_nome_duplicado)
                        null -> null
                    }
                OutlinedTextField(
                    value = nome,
                    onValueChange = onNome,
                    label = { Text(stringResource(R.string.conta_nome)) },
                    isError = textoErro != null,
                    supportingText = textoErro?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag(TagsCadastros.NOME),
                )
                extras()
                if (arquivado != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(rotuloArquivado, modifier = Modifier.weight(1f))
                        Switch(checked = arquivado, onCheckedChange = onArquivado, modifier = Modifier.testTag(TagsCadastros.ARQUIVADO))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSalvar, modifier = Modifier.testTag(TagsCadastros.SALVAR)) { Text(stringResource(R.string.salvar)) }
        },
        dismissButton = {
            Row {
                if (onExcluir != null) {
                    TextButton(onClick = onExcluir, modifier = Modifier.testTag(TagsCadastros.EXCLUIR)) {
                        Text(stringResource(R.string.excluir))
                    }
                }
                TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) }
            }
        },
    )
}
