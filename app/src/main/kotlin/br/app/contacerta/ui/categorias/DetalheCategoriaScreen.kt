package br.app.contacerta.ui.categorias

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.format.PercentualBr
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.ValorMonetario

/** Detalhamento de uma categoria por subcategoria, com valor e percentual (US6-4). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalheCategoriaScreen(
    onVoltar: () -> Unit,
    viewModel: DetalheCategoriaViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detalhe_titulo, estado.nome)) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.voltar))
                    }
                },
            )
        },
    ) { padding -> if (!estado.carregando) DetalheConteudo(estado, Modifier.padding(padding)) }
}

/** Lista do detalhe (sem estado). */
@Composable
fun DetalheConteudo(
    estado: DetalheUiState,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item { Text(estado.periodo.rotulo(), style = MaterialTheme.typography.bodySmall) }
        if (estado.itens.isEmpty()) {
            item { Text(stringResource(R.string.detalhe_vazio), modifier = Modifier.padding(vertical = 16.dp)) }
        } else {
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(stringResource(R.string.vg_despesas), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    ValorMonetario(
                        estado.total,
                        estilo = EstiloValor.SAIDA,
                        textStyle = MaterialTheme.typography.titleMedium,
                        umaLinha = true,
                    )
                }
            }
            items(estado.itens, key = { it.subcategoriaId ?: "" }) { item ->
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (item.subcategoriaId ==
                                null
                            ) {
                                stringResource(R.string.sem_subcategoria)
                            } else {
                                item.nome
                            },
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(PercentualBr.formatar(item.valor, estado.total), style = MaterialTheme.typography.bodySmall)
                    }
                    ValorMonetario(item.valor, estilo = EstiloValor.SAIDA, umaLinha = true)
                }
                HorizontalDivider()
            }
        }
    }
}
