package br.app.contacerta.ui.contas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResumoConta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.components.BarraTitulo
import br.app.contacerta.ui.components.Cartao
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.SeletorPeriodoBar
import br.app.contacerta.ui.components.ValorMonetario

/** Movimento do período por conta (US5-5): consolidado e um cartão por conta; tocar abre a lista filtrada. */
@Composable
fun MovimentoContasScreen(
    onVoltar: () -> Unit,
    onAbrirLancamentos: () -> Unit,
    viewModel: ContasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        BarraTitulo(stringResource(R.string.contas_movimento), onVoltar)
        SeletorPeriodoBar(estado.periodo, estado.anos, viewModel::escolherMes, viewModel::escolherAno)
        MovimentoContasConteudo(
            estado = estado,
            onAbrirConta = { id ->
                viewModel.abrirLancamentosDa(id)
                onAbrirLancamentos()
            },
            onTentarNovamente = viewModel::tentarNovamente,
        )
    }
}

/** Conteúdo sem ViewModel (usado nos screenshots). */
@Composable
fun MovimentoContasConteudo(
    estado: ContasUiState,
    onAbrirConta: (Id) -> Unit = {},
    onTentarNovamente: () -> Unit = {},
) {
    when {
        estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
        estado.carregando -> Box(Modifier.fillMaxSize())
        else ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Movimento(stringResource(R.string.contas_consolidado), estado.consolidado) }
                items(estado.ativas + estado.arquivadas, key = { it.conta.id }) { item ->
                    val nome = item.conta.nome
                    Movimento(
                        if (item.conta.arquivada) "$nome • ${stringResource(R.string.contas_arquivada)}" else nome,
                        item.resumo,
                        Modifier.clickable(onClickLabel = stringResource(R.string.contas_abrir, nome)) { onAbrirConta(item.conta.id) },
                    )
                }
            }
    }
}

@Composable
private fun Movimento(
    titulo: String,
    r: ResumoConta,
    modifier: Modifier = Modifier,
) {
    Cartao(Modifier.fillMaxWidth()) {
        Column(modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Linha(R.string.contas_entradas, r.entradas, EstiloValor.ENTRADA)
            Linha(R.string.contas_saidas, r.saidas, EstiloValor.SAIDA)
            if (r.recebidas != Money.ZERO) Linha(R.string.contas_recebidas, r.recebidas, EstiloValor.TRANSFERENCIA)
            if (r.enviadas != Money.ZERO) Linha(R.string.contas_enviadas, r.enviadas, EstiloValor.TRANSFERENCIA)
            Linha(R.string.contas_resultado, r.resultado, EstiloValor.SINAL)
            Text(
                pluralStringResource(R.plurals.contas_lancamentos, r.quantidade, r.quantidade),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Linha(
    rotulo: Int,
    valor: Money,
    estilo: EstiloValor,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val texto = MaterialTheme.typography.bodyMedium
        Text(stringResource(rotulo), style = texto, modifier = Modifier.weight(1f))
        ValorMonetario(valor, estilo = estilo, textStyle = texto, umaLinha = true)
    }
}
