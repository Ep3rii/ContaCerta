package br.app.contacerta.ui.faturas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.calc.Fatura
import br.app.contacerta.domain.calc.FaturasDoCartao
import br.app.contacerta.domain.calc.SituacaoFatura
import br.app.contacerta.domain.format.DataBr
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.components.BotaoContorno
import br.app.contacerta.ui.components.BotaoPrincipal
import br.app.contacerta.ui.components.CartaoFatura
import br.app.contacerta.ui.components.EstadoVazio
import br.app.contacerta.ui.components.ResumoFaturas
import br.app.contacerta.ui.components.TelaComTitulo
import br.app.contacerta.ui.theme.Movimento

/** Faturas de um cartão de crédito, da mais nova para a mais antiga, com as compras de cada uma. */
@Composable
fun FaturasScreen(
    onVoltar: () -> Unit,
    viewModel: FaturasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val registrado = stringResource(R.string.fatura_pagamento_registrado)
    LaunchedEffect(viewModel) { viewModel.pagos.collect { avisos.showSnackbar(registrado) } }
    TelaComTitulo(estado.cartao?.nome ?: stringResource(R.string.faturas_titulo), onVoltar, avisos) {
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
        val aPagar = estado.faturas.filter { it.situacao != SituacaoFatura.FUTURA && it.falta.isPositive }
        // A mais antiga com valor a pagar é a que importa agora: só ela tem o botão principal.
        val primeira = aPagar.minByOrNull { it.fechamento }
        item { ResumoFaturas(Money.sum(aPagar.map { it.falta }), primeira?.vencimento?.let(DataBr::formatar)) }
        items(FaturasDoCartao.emOrdemDeAtencao(estado.faturas), key = { it.fechamento.toString() }) { f ->
            CartaoFatura(f, Modifier.animateItem(placementSpec = Movimento.medio())) {
                when {
                    f == primeira ->
                        BotaoPrincipal(stringResource(R.string.fatura_pagar), {
                            onPagar(f)
                        }, Modifier.testTag(TagsFaturas.PAGAR))
                    f in aPagar -> BotaoContorno(stringResource(R.string.fatura_pagar), { onPagar(f) })
                }
            }
        }
    }
}
