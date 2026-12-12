package br.app.contacerta.ui.visaogeral

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.app.contacerta.R
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.relatorio.RelatorioDoPeriodo
import br.app.contacerta.ui.components.CartaoSecao
import br.app.contacerta.ui.components.EstiloValor
import br.app.contacerta.ui.components.LinhaComparacao
import br.app.contacerta.ui.components.LinhaCompromisso
import br.app.contacerta.ui.components.LinhaFaixa
import br.app.contacerta.ui.components.LinhaMaiorGasto
import br.app.contacerta.ui.components.LinhaValor
import br.app.contacerta.ui.components.RankingDespesas
import br.app.contacerta.ui.components.TextoCorpo
import br.app.contacerta.ui.components.TituloBloco
import br.app.contacerta.ui.lancamentos.rotulo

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

/**
 * "Para onde foi" (spec 017, P2): categorias de despesa, maiores gastos, contas, formas, receitas, médias e a regra do
 * período, do mais consultado para o menos.
 */
@Composable
internal fun BlocoParaOndeFoi(
    estado: VisaoGeralUiState,
    onAbrirCategoria: (Id) -> Unit,
) {
    val r = estado.relatorio
    CartaoSecao(stringResource(R.string.vg_categorias)) {
        if (estado.semDespesas) {
            TextoCorpo(
                stringResource(R.string.vg_sem_despesas),
            )
        } else {
            RankingDespesas(estado.categorias, onAbrirCategoria)
        }
    }
    if (r.maioresGastos.isNotEmpty()) {
        CartaoSecao(stringResource(R.string.vg_maiores_gastos)) { r.maioresGastos.forEach { LinhaMaiorGasto(it) } }
    }
    if (r.despesasPorConta.isNotEmpty()) {
        CartaoSecao(stringResource(R.string.vg_despesas_contas)) { RankingDespesas(r.despesasPorConta, onAbrir = null) }
    }
    if (estado.formas.isNotEmpty()) {
        val formas =
            estado.formas.map { (forma, valor) ->
                TotalCategoria("forma_$forma", stringResource(forma?.rotulo() ?: R.string.forma_nao_informada), valor)
            }
        CartaoSecao(stringResource(R.string.vg_formas)) { RankingDespesas(formas, onAbrir = null) }
    }
    if (r.receitasPorCategoria.isNotEmpty()) {
        CartaoSecao(stringResource(R.string.vg_receitas_categorias)) { RankingDespesas(r.receitasPorCategoria, onAbrir = null) }
    }
    if (r.maioresGastos.isNotEmpty()) {
        CartaoSecao(stringResource(R.string.vg_medias)) {
            LinhaValor(stringResource(R.string.vg_media_dia), r.mediaPorDia, EstiloValor.SAIDA)
            LinhaValor(stringResource(R.string.vg_media_gasto), r.mediaPorGasto, EstiloValor.SAIDA)
        }
    }
    val regra = estado.regra
    if (regra != null && !regra.semReceitas) {
        CartaoSecao(stringResource(R.string.vg_regra_periodo)) { regra.faixas.forEach { LinhaFaixa(it, regra.receitas) } }
    }
}

/** "Próximos meses" (spec 017, P2): parcelas, lançamentos futuros e repetições. Some se não houver nada a mostrar. */
@Composable
internal fun BlocoProximosMeses(r: RelatorioDoPeriodo) {
    if (r.compromissos.isEmpty()) return
    TituloBloco(stringResource(R.string.vg_bloco_proximos))
    CartaoSecao(stringResource(R.string.vg_compromissos), stringResource(R.string.vg_compromissos_sub)) {
        r.compromissos.forEach { LinhaCompromisso(it) }
    }
}
