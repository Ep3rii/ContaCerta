package br.app.contacerta.ui.faturas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Fatura
import br.app.contacerta.domain.calc.SituacaoFatura
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.CartaoFatura
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.TelaComTitulo
import br.app.contacerta.ui.theme.Movimento

/** Faturas de um cartão de crédito, da mais nova para a mais antiga, com as compras de cada uma. */
@Composable
fun FaturasScreen(
    onVoltar: () -> Unit,
    viewModel: FaturasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    TelaComTitulo(estado.cartao?.nome ?: stringResource(R.string.faturas_titulo), onVoltar) {
        FaturasConteudo(estado, viewModel::pedirPagamento)
    }
    estado.pagando?.let { PagarFaturaDialog(it, estado.origens, estado.falhaPagamento, viewModel::pagar, viewModel::cancelarPagamento) }
}

/** Conteúdo sem ViewModel (usado nos screenshots). */
@Composable
fun FaturasConteudo(
    estado: FaturasUiState,
    onPagar: (Fatura) -> Unit = {},
) {
    if (estado.carregando) return
    if (estado.faturas.isEmpty()) {
        EstadoVazio(stringResource(R.string.faturas_vazio_titulo), stringResource(R.string.faturas_vazio_texto))
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(estado.faturas, key = { it.fechamento.toString() }) { f ->
            CartaoFatura(f, Modifier.animateItem(placementSpec = Movimento.medio())) {
                // Só a fatura fechada ou aberta, com valor a pagar, tem o botão.
                if (f.falta.isPositive && f.situacao != SituacaoFatura.FUTURA) {
                    BotaoPrincipal(stringResource(R.string.fatura_pagar), { onPagar(f) }, Modifier.testTag(TagsFaturas.PAGAR))
                }
            }
        }
    }
}
