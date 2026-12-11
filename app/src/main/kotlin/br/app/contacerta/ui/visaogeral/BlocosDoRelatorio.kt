package br.app.contacerta.ui.visaogeral

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.relatorio.RelatorioDoPeriodo
import br.app.contacerta.ui.components.CartaoSecao
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.LinhaComparacao
import br.app.contacerta.ui.components.LinhaCompromisso
import br.app.contacerta.ui.components.LinhaFaixa
import br.app.contacerta.ui.components.LinhaMaiorGasto
import br.app.contacerta.ui.components.LinhaValor
import br.app.contacerta.ui.components.RankingDespesas

/** Comparação com o período anterior; não aparece em "Todo o período" (spec 014, US3). */
@Composable
internal fun BlocoComparacao(r: RelatorioDoPeriodo) {
    if (r.receitas.anterior == null) return
    CartaoSecao(stringResource(R.string.vg_comparacao)) {
        LinhaComparacao(stringResource(R.string.vg_receitas), r.receitas, EstiloValor.ENTRADA, subirEhBom = true)
        LinhaComparacao(stringResource(R.string.vg_despesas), r.despesas, EstiloValor.SAIDA, subirEhBom = false)
        LinhaComparacao(stringResource(R.string.vg_saldo), r.saldo, EstiloValor.SINAL, subirEhBom = true)
    }
}

/** Receitas por categoria, despesas por conta, regra, maiores gastos, médias e compromissos (spec 014, US3). */
@Composable
internal fun BlocosDetalhados(
    r: RelatorioDoPeriodo,
    regra: ResultadoRegra?,
) {
    if (r.receitasPorCategoria.isNotEmpty()) {
        CartaoSecao(stringResource(R.string.vg_receitas_categorias)) { RankingDespesas(r.receitasPorCategoria, onAbrir = null) }
    }
    if (r.despesasPorConta.isNotEmpty()) {
        CartaoSecao(stringResource(R.string.vg_despesas_contas)) { RankingDespesas(r.despesasPorConta, onAbrir = null) }
    }
    if (regra != null && !regra.semReceitas) {
        CartaoSecao(stringResource(R.string.vg_regra_periodo)) { regra.faixas.forEach { LinhaFaixa(it, regra.receitas) } }
    }
    if (r.maioresGastos.isNotEmpty()) {
        CartaoSecao(stringResource(R.string.vg_maiores_gastos)) { r.maioresGastos.forEach { LinhaMaiorGasto(it) } }
        CartaoSecao(stringResource(R.string.vg_medias)) {
            LinhaValor(stringResource(R.string.vg_media_dia), r.mediaPorDia, EstiloValor.SAIDA)
            LinhaValor(stringResource(R.string.vg_media_gasto), r.mediaPorGasto, EstiloValor.SAIDA)
        }
    }
    if (r.compromissos.isNotEmpty()) {
        CartaoSecao(stringResource(R.string.vg_compromissos), stringResource(R.string.vg_compromissos_sub)) {
            r.compromissos.forEach { LinhaCompromisso(it) }
        }
    }
}
