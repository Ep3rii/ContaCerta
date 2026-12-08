package br.app.contacerta.ui.cadastros

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.repo.TipoCadastro
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.SeletorOpcoes

/** Grupos e a faixa de cada um na regra 50/30/20 (FR-015), com arquivar e excluir com destino. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GruposEditScreen(
    onVoltar: () -> Unit,
    viewModel: CadastrosViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.grupos_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::novoGrupo, modifier = Modifier.testTag(TagsCadastros.NOVO_GRUPO)) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(stringResource(R.string.grupos_novo))
                    }
                },
            )
        },
    ) { padding -> GruposConteudo(estado, onEditar = viewModel::editarGrupo, modifier = Modifier.padding(padding)) }
    estado.grupo?.let { f ->
        FormularioDialog(
            titulo = stringResource(if (f.id == null) R.string.grupo_novo_titulo else R.string.grupo_editar_titulo),
            nome = f.nome,
            erro = f.erro,
            onNome = { t -> viewModel.alterarGrupo { it.copy(nome = t) } },
            arquivado = f.arquivado.takeIf { f.id != null },
            rotuloArquivado = stringResource(R.string.grupo_arquivado),
            onArquivado = { v -> viewModel.alterarGrupo { it.copy(arquivado = v) } },
            onSalvar = viewModel::salvarGrupo,
            onExcluir = f.id?.let { id -> { viewModel.pedirExclusao(TipoCadastro.GRUPO, id) } },
            onCancelar = viewModel::fecharFormularios,
        ) {
            SeletorOpcoes(
                rotulo = stringResource(R.string.grupo_faixa),
                opcoes = FaixaRegra.entries.map { it to stringResource(it.rotulo()) },
                selecionado = f.faixa,
                onSelecionar = { v -> viewModel.alterarGrupo { it.copy(faixa = v) } },
                tag = TagsCadastros.FAIXA,
            )
        }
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

/** Lista de grupos (sem estado; usada também nos screenshots). */
@Composable
fun GruposConteudo(
    estado: CadastrosUiState,
    onEditar: (Grupo) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (estado.erroGravacao) item { Text(stringResource(R.string.cadastro_erro_gravacao), color = MaterialTheme.colorScheme.error) }
        items(estado.grupos, key = { it.id }) { g ->
            Cartao(Modifier.fillMaxWidth()) {
                Column(Modifier.clickable { onEditar(g) }.padding(16.dp).fillMaxWidth().testTag(TagsCadastros.grupo(g.id))) {
                    Text(g.nome, style = MaterialTheme.typography.titleMedium)
                    val faixa = stringResource(g.faixa.rotulo())
                    Text(
                        if (g.arquivado) "$faixa • ${stringResource(R.string.contas_arquivada)}" else faixa,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
