package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.app.contacerta.R
import br.app.contacerta.domain.filter.CampoOrdenacao

/** Busca, ordenação e acesso ao painel de filtros. */
@Composable
fun BarraConsulta(
    estado: ListaUiState,
    onTexto: (String) -> Unit,
    onOrdenar: (CampoOrdenacao) -> Unit,
    onAbrirFiltros: () -> Unit,
    onLimpar: () -> Unit,
    acoes: @Composable () -> Unit = {},
) {
    val f = estado.filtro
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = f.texto,
            onValueChange = onTexto,
            singleLine = true,
            label = { Text(stringResource(R.string.buscar)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (f.texto.isNotEmpty()) {
                    IconButton(onClick = {
                        onTexto("")
                    }) { Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.limpar_busca)) }
                }
            },
            modifier = Modifier.fillMaxWidth().testTag(TagsLista.BUSCA),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                CampoOrdenacao.DATA to R.string.ordem_data,
                CampoOrdenacao.ENTRADA to R.string.ordem_entrada,
                CampoOrdenacao.SAIDA to R.string.ordem_saida,
            ).forEach { (campo, rotulo) ->
                val ativo = estado.ordenacao.campo == campo
                val sentido = stringResource(if (estado.ordenacao.crescente) R.string.ordem_crescente else R.string.ordem_decrescente)
                val nome = stringResource(rotulo)
                val ordenarPor = stringResource(R.string.ordenar_por)
                FilterChip(
                    selected = ativo,
                    onClick = { onOrdenar(campo) },
                    label = { Text(nome) },
                    trailingIcon =
                        if (ativo) {
                            {
                                Icon(
                                    if (estado.ordenacao.crescente) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                    contentDescription = null,
                                )
                            }
                        } else {
                            null
                        },
                    modifier =
                        Modifier
                            .testTag("lista_ordem_${campo.name}")
                            .semantics { contentDescription = if (ativo) "$ordenarPor $nome, $sentido" else nome },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onAbrirFiltros, modifier = Modifier.testTag(TagsLista.FILTROS)) {
                Icon(Icons.Filled.FilterList, contentDescription = null)
                Text(
                    if (f.ativo) stringResource(R.string.filtros_ativos, f.criterios) else stringResource(R.string.filtros),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            if (f.ativo) {
                TextButton(onClick = onLimpar, modifier = Modifier.testTag(TagsLista.LIMPAR)) {
                    Text(stringResource(R.string.limpar_filtros))
                }
            }
            Spacer(Modifier.weight(1f))
            acoes()
        }
    }
}
