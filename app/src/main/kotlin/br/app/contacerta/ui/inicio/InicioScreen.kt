package br.app.contacerta.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.app.contacerta.R
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.components.AcaoRapida
import br.app.contacerta.ui.components.AcoesMes
import br.app.contacerta.ui.components.AvisoDiscreto
import br.app.contacerta.ui.components.AvisoFatura
import br.app.contacerta.ui.components.CabecalhoInicio
import br.app.contacerta.ui.components.CartaoResumoRegra
import br.app.contacerta.ui.components.CartaoSaldo
import br.app.contacerta.ui.components.EstadoErro
import br.app.contacerta.ui.components.nomeCurto

/** Início (spec 003, US2): saldo, mês atual, ações rápidas, regra 50/30/20 e últimas transações. */
@Composable
fun InicioScreen(
    acoes: AcoesInicio,
    viewModel: InicioViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val acoesMes = AcoesMes(viewModel::moverMes, viewModel::escolherMes, viewModel::escolherAno, viewModel::voltarAoMesAtual)
    // A lista e a regra abrem no mês que estava na tela (spec 019, O3).
    val comMes =
        acoes.copy(
            onVerTodas = {
                viewModel.levarMes()
                acoes.onVerTodas()
            },
            onRegra = {
                viewModel.levarMes()
                acoes.onRegra()
            },
        )
    InicioConteudo(estado, comMes, viewModel::tentarNovamente, acoesMes)
}

/** Conteúdo sem ViewModel (usado nos screenshots). */
@Composable
fun InicioConteudo(
    estado: InicioUiState,
    acoes: AcoesInicio,
    onTentarNovamente: () -> Unit = {},
    acoesMes: AcoesMes = AcoesMes(),
) {
    Column(
        // Embaixo, espaço para o botão + não cobrir o último lançamento (spec 017, E2).
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CabecalhoInicio(estado, acoes)
        when {
            estado.carregando -> Unit
            estado.erro -> EstadoErro(stringResource(R.string.erro_carregar), onTentarNovamente = onTentarNovamente)
            else -> {
                if (estado.avisoNuvem) {
                    AvisoDiscreto(stringResource(R.string.inicio_aviso_nuvem), acoes.onNuvem, Modifier.testTag(TagsInicio.AVISO_NUVEM))
                }
                estado.faturaParaPagar?.let { AvisoFatura(it) { acoes.onFatura(it.cartao.id) } }
                CartaoSaldo(estado, acoes, acoesMes)
                AcoesRapidas(acoes.onNovo)
                CartaoResumoRegra(estado.regra, acoes.onRegra, nomeCurto(estado.mesResumo).takeIf { !estado.noMesAtual })
                UltimasTransacoes(estado.ultimas, acoes)
            }
        }
    }
}

@Composable
private fun AcoesRapidas(onNovo: (TipoLancamento) -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val m = Modifier.weight(1f)
        AcaoRapida(
            R.string.inicio_entrada,
            Icons.Filled.SouthWest,
            c.primaryContainer to c.primary,
            m.testTag(TagsInicio.acao(TipoLancamento.ENTRADA)),
        ) {
            onNovo(TipoLancamento.ENTRADA)
        }
        AcaoRapida(
            R.string.inicio_saida,
            Icons.Filled.NorthEast,
            c.errorContainer to c.error,
            m.testTag(TagsInicio.acao(TipoLancamento.SAIDA)),
        ) {
            onNovo(TipoLancamento.SAIDA)
        }
        AcaoRapida(
            R.string.inicio_transferir,
            Icons.Filled.SwapHoriz,
            c.tertiaryContainer to c.tertiary,
            m.testTag(TagsInicio.acao(TipoLancamento.TRANSFERENCIA)),
        ) { onNovo(TipoLancamento.TRANSFERENCIA) }
    }
}
