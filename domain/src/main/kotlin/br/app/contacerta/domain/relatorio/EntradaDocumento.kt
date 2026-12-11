package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDateTime

/**
 * O que o documento exportado reúne: o [relatorio] e a [regra] do período, as despesas por categoria e por forma
 * (já com os nomes de tela) e os lançamentos do período.
 */
data class EntradaDocumento(
    val rotuloPeriodo: String,
    val geradoEm: LocalDateTime,
    val relatorio: RelatorioDoPeriodo,
    val regra: ResultadoRegra?,
    val nomesFaixas: Map<FaixaRegra, String>,
    val despesasPorCategoria: List<TotalCategoria>,
    val despesasPorForma: List<Pair<String, Money>>,
    val lancamentos: List<Lancamento>,
    val nomesContas: Map<Id, String>,
    val nomesCategorias: Map<Id, String>,
)
