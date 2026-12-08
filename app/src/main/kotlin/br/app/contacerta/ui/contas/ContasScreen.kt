package br.app.contacerta.ui.contas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResumoConta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.SeletorPeriodoBar
import br.app.contacerta.ui.components.ValorMonetario

/** Identificadores da aba Contas para testes de UI. */
object TagsContas {
    const val NOVA = "contas_nova"
    const val CONSOLIDADO = "contas_consolidado"
    const val ARQUIVADAS = "contas_arquivadas"
    const val REORDENAR = "contas_reordenar"

    fun card(id: Id) = "conta_card_$id"

    fun editar(id: Id) = "conta_editar_$id"
}

/** Aba Contas (US5-5): consolidado do período e um card por conta; tocar abre a lista filtrada (US5-6). */
@Composable
fun ContasScreen(
    onAbrirLancamentos: () -> Unit,
    onEditarConta: (Id?) -> Unit,
    viewModel: ContasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        SeletorPeriodoBar(estado.periodo, estado.anos, viewModel::escolherMes, viewModel::escolherAno)
        ContasConteudo(
            estado = estado,
            onAbrirConta = { id ->
                viewModel.abrirLancamentosDa(id)
                onAbrirLancamentos()
            },
            onEditarConta = onEditarConta,
            onTentarNovamente = viewModel::tentarNovamente,
            onReordenar = viewModel::reordenar,
        )
    }
}

/** Conteúdo sem estado da aba Contas (usado também nos screenshots). */
@Composable
fun ContasConteudo(
    estado: ContasUiState,
    onAbrirConta: (Id) -> Unit,
    onEditarConta: (Id?) -> Unit,
    onTentarNovamente: () -> Unit = {},
    onReordenar: (List<Id>) -> Unit = {},
) {
    var mostrarArquivadas by rememberSaveable { mutableStateOf(false) }
    var reordenando by rememberSaveable { mutableStateOf(false) }
    when {
        estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
        estado.carregando -> Box(Modifier.fillMaxSize())
        estado.ativas.isEmpty() && estado.arquivadas.isEmpty() ->
            EstadoVazio(
                titulo = stringResource(R.string.contas_vazio_titulo),
                texto = stringResource(R.string.contas_vazio_texto),
                acao = stringResource(R.string.contas_nova),
                onAcao = { onEditarConta(null) },
            )
        reordenando ->
            ReordenarContas(
                contas = estado.ativas.map { it.conta },
                onConcluir = {
                    reordenando = false
                    onReordenar(it)
                },
                onCancelar = { reordenando = false },
            )
        else ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // Espaço para o botão "Novo lançamento", que flutua no canto inferior.
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Consolidado(estado.consolidado) }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.nav_contas),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        if (estado.ativas.size > 1) {
                            IconButton(onClick = { reordenando = true }, modifier = Modifier.testTag(TagsContas.REORDENAR)) {
                                Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.contas_reordenar))
                            }
                        }
                        TextButton(onClick = { onEditarConta(null) }, modifier = Modifier.testTag(TagsContas.NOVA)) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text(stringResource(R.string.contas_nova), modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
                items(estado.ativas, key = { it.conta.id }) { CardConta(it, onAbrirConta, onEditarConta) }
                if (estado.arquivadas.isNotEmpty()) {
                    item {
                        TextButton(onClick = {
                            mostrarArquivadas = !mostrarArquivadas
                        }, modifier = Modifier.testTag(TagsContas.ARQUIVADAS)) {
                            Icon(if (mostrarArquivadas) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
                            Text(
                                stringResource(R.string.contas_arquivadas, estado.arquivadas.size),
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                    if (mostrarArquivadas) items(estado.arquivadas, key = { it.conta.id }) { CardConta(it, onAbrirConta, onEditarConta) }
                }
            }
    }
}

@Composable
private fun Consolidado(r: ResumoConta) {
    ElevatedCard(Modifier.fillMaxWidth().testTag(TagsContas.CONSOLIDADO)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.contas_consolidado),
                style = MaterialTheme.typography.titleMedium,
                modifier =
                    Modifier.semantics {
                        heading()
                    },
            )
            Linha(R.string.contas_resultado, r.resultado, EstiloValor.SINAL, destaque = true)
            Linha(R.string.contas_entradas, r.entradas, EstiloValor.ENTRADA)
            Linha(R.string.contas_saidas, r.saidas, EstiloValor.SAIDA)
            Linha(R.string.contas_recebidas, r.recebidas, EstiloValor.TRANSFERENCIA)
            Linha(R.string.contas_enviadas, r.enviadas, EstiloValor.TRANSFERENCIA)
        }
    }
}

@Composable
private fun CardConta(
    item: ItemConta,
    onAbrir: (Id) -> Unit,
    onEditar: (Id?) -> Unit,
) {
    val conta = item.conta
    val descricaoAbrir = stringResource(R.string.contas_abrir, conta.nome)
    Card(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = descricaoAbrir) { onAbrir(conta.id) }
            .testTag(TagsContas.card(conta.id)),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color(conta.cor)),
                    contentAlignment = Alignment.Center,
                ) { Icon(iconeDaConta(conta.icone), contentDescription = null, tint = Color.White) }
                Column(Modifier.weight(1f)) {
                    Text(conta.nome, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val tipo = stringResource(conta.tipo.rotulo())
                    Text(
                        if (conta.arquivada) "$tipo • ${stringResource(R.string.contas_arquivada)}" else tipo,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val descricaoEditar = stringResource(R.string.contas_editar, conta.nome)
                IconButton(
                    onClick = { onEditar(conta.id) },
                    modifier = Modifier.testTag(TagsContas.editar(conta.id)).semantics { contentDescription = descricaoEditar },
                ) { Icon(Icons.Filled.Edit, contentDescription = null) }
            }
            Linha(R.string.contas_saldo_atual, item.saldo, EstiloValor.SINAL, destaque = true)
            val r = item.resumo
            Linha(R.string.contas_entradas, r.entradas, EstiloValor.ENTRADA)
            Linha(R.string.contas_saidas, r.saidas, EstiloValor.SAIDA)
            if (r.recebidas != Money.ZERO) Linha(R.string.contas_recebidas, r.recebidas, EstiloValor.TRANSFERENCIA)
            if (r.enviadas != Money.ZERO) Linha(R.string.contas_enviadas, r.enviadas, EstiloValor.TRANSFERENCIA)
            Linha(R.string.contas_resultado, r.resultado, EstiloValor.SINAL)
            Text(pluralStringResource(R.plurals.contas_lancamentos, r.quantidade, r.quantidade), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Linha(
    rotulo: Int,
    valor: Money,
    estilo: EstiloValor,
    destaque: Boolean = false,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val texto = if (destaque) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
        Text(stringResource(rotulo), style = texto, modifier = Modifier.weight(1f))
        ValorMonetario(valor, estilo = estilo, textStyle = texto, umaLinha = true)
    }
}
