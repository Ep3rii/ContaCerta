package br.app.contacerta.ui.contas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.FONTE_AMPLIADA
import br.app.contacerta.ui.components.ValorMonetario
import br.app.contacerta.ui.sincronizacao.CartaoSincronizacao

/** Identificadores da aba Contas para testes de UI. */
object TagsContas {
    const val NOVA = "contas_nova"
    const val MOVIMENTO = "contas_movimento"
    const val TRANSFERIR = "contas_transferir"
    const val ARQUIVADAS = "contas_arquivadas"
    const val REORDENAR = "contas_reordenar"

    fun card(id: Id) = "conta_card_$id"

    fun editar(id: Id) = "conta_editar_$id"
}

/** Destinos alcançados a partir da aba Contas. */
data class AcoesContas(
    val onAbrirLancamentos: () -> Unit = {},
    val onEditarConta: (Id?) -> Unit = {},
    val onMovimento: () -> Unit = {},
    val onTransferir: () -> Unit = {},
    val onSincronizacao: () -> Unit = {},
)

/** Aba Contas (spec 003): saldo de cada conta, transferência e sincronização. Tocar numa conta abre a lista filtrada (US5-6). */
@Composable
fun ContasScreen(
    acoes: AcoesContas,
    viewModel: ContasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    ContasConteudo(
        estado = estado,
        acoes = acoes,
        onAbrirConta = { id ->
            viewModel.abrirLancamentosDa(id)
            acoes.onAbrirLancamentos()
        },
        onTentarNovamente = viewModel::tentarNovamente,
        onReordenar = viewModel::reordenar,
    ) { CartaoSincronizacao(acoes.onSincronizacao) }
}

/** Conteúdo sem ViewModel (usado também nos screenshots). */
@Composable
fun ContasConteudo(
    estado: ContasUiState,
    acoes: AcoesContas = AcoesContas(),
    onAbrirConta: (Id) -> Unit = {},
    onTentarNovamente: () -> Unit = {},
    onReordenar: (List<Id>) -> Unit = {},
    sincronizacao: @Composable () -> Unit = {},
) {
    var reordenando by rememberSaveable { mutableStateOf(false) }
    when {
        estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
        estado.carregando -> Box(Modifier.fillMaxSize())
        estado.ativas.isEmpty() && estado.arquivadas.isEmpty() ->
            EstadoVazio(
                titulo = stringResource(R.string.contas_vazio_titulo),
                texto = stringResource(R.string.contas_vazio_texto),
                acao = stringResource(R.string.contas_nova),
                onAcao = { acoes.onEditarConta(null) },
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
        else -> ListaContas(estado, acoes, onAbrirConta, { reordenando = true }, sincronizacao)
    }
}

@Composable
private fun ListaContas(
    estado: ContasUiState,
    acoes: AcoesContas,
    onAbrirConta: (Id) -> Unit,
    onReordenar: () -> Unit,
    sincronizacao: @Composable () -> Unit,
) {
    var mostrarArquivadas by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Cabecalho(estado, onReordenar) { acoes.onEditarConta(null) } }
        if (estado.ativas.isNotEmpty()) item { CartaoContas(estado.ativas, onAbrirConta, acoes.onEditarConta) }
        if (estado.arquivadas.isNotEmpty()) {
            item {
                TextButton(onClick = { mostrarArquivadas = !mostrarArquivadas }, modifier = Modifier.testTag(TagsContas.ARQUIVADAS)) {
                    Icon(if (mostrarArquivadas) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
                    Text(stringResource(R.string.contas_arquivadas, estado.arquivadas.size), modifier = Modifier.padding(start = 4.dp))
                }
            }
            if (mostrarArquivadas) item { CartaoContas(estado.arquivadas, onAbrirConta, acoes.onEditarConta) }
        }
        item { Botao(R.string.contas_transferir, Icons.Filled.SwapHoriz, TagsContas.TRANSFERIR, acoes.onTransferir) }
        item { Botao(R.string.contas_movimento, Icons.Filled.BarChart, TagsContas.MOVIMENTO, acoes.onMovimento) }
        item { sincronizacao() }
        item { SemInternet() }
    }
}

@Composable
private fun Cabecalho(
    estado: ContasUiState,
    onReordenar: () -> Unit,
    onNova: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.nav_contas),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val texto = MaterialTheme.typography.bodyMedium
                Text(stringResource(R.string.contas_saldo_total), style = texto, color = c.onSurfaceVariant)
                ValorMonetario(estado.saldoTotal, textStyle = texto.copy(fontWeight = FontWeight.SemiBold), umaLinha = true)
            }
        }
        if (estado.ativas.size > 1) {
            IconButton(onClick = onReordenar, modifier = Modifier.testTag(TagsContas.REORDENAR)) {
                Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.contas_reordenar))
            }
        }
        OutlinedIconButton(
            onClick = onNova,
            colors = IconButtonDefaults.outlinedIconButtonColors(containerColor = c.surfaceContainerLowest, contentColor = c.onSurface),
            border = BorderStroke(1.dp, c.outlineVariant),
            modifier = Modifier.testTag(TagsContas.NOVA),
        ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.contas_nova)) }
    }
}

@Composable
private fun CartaoContas(
    itens: List<ItemConta>,
    onAbrir: (Id) -> Unit,
    onEditar: (Id?) -> Unit,
) {
    Cartao(Modifier.fillMaxWidth()) {
        itens.forEachIndexed { i, item ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
            LinhaConta(item, onAbrir, onEditar)
        }
    }
}

@Composable
private fun LinhaConta(
    item: ItemConta,
    onAbrir: (Id) -> Unit,
    onEditar: (Id?) -> Unit,
) {
    val conta = item.conta
    // Com a fonte ampliada (FR-037), o saldo desce para baixo do nome.
    val saldoAbaixo = LocalDensity.current.fontScale > FONTE_AMPLIADA
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.contas_abrir, conta.nome)) { onAbrir(conta.id) }
            .testTag(TagsContas.card(conta.id))
            .heightIn(min = 60.dp)
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).background(Color(conta.cor), MaterialTheme.shapes.small), Alignment.Center) {
            Icon(iconeDaConta(conta.icone), contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(conta.nome, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(conta.tipo.rotulo()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (saldoAbaixo) Saldo(item.saldo)
        }
        if (!saldoAbaixo) Saldo(item.saldo)
        val descricaoEditar = stringResource(R.string.contas_editar, conta.nome)
        IconButton(
            onClick = { onEditar(conta.id) },
            modifier = Modifier.testTag(TagsContas.editar(conta.id)).semantics { contentDescription = descricaoEditar },
        ) {
            val cor = MaterialTheme.colorScheme.onSurfaceVariant
            Icon(Icons.Filled.Edit, contentDescription = null, tint = cor, modifier = Modifier.size(20.dp))
        }
    }
}

/** Saldo atual (S1), em vermelho quando negativo. */
@Composable
private fun Saldo(valor: Money) {
    ValorMonetario(
        valor,
        estilo = if (valor.cents < 0) EstiloValor.SINAL else EstiloValor.NEUTRO,
        textStyle = MaterialTheme.typography.titleSmall,
        umaLinha = true,
    )
}

@Composable
private fun Botao(
    texto: Int,
    icone: ImageVector,
    tag: String,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = c.surfaceContainerLowest, contentColor = c.tertiary),
        border = BorderStroke(1.dp, c.outlineVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(tag),
    ) {
        Icon(icone, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(stringResource(texto), modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun SemInternet() {
    val c = MaterialTheme.colorScheme
    Surface(color = c.primaryContainer, contentColor = c.onPrimaryContainer, shape = MaterialTheme.shapes.large) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Filled.PhoneAndroid, contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.contas_offline_titulo), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.contas_offline_texto), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
