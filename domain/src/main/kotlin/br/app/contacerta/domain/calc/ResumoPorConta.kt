package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento

/** Regra C1: movimento de cada conta no período (inclui datas futuras, como os demais totais do período). */
object ResumoPorConta {
    /** Resumo por conta dos [lancamentos] dentro do [periodo]. Contas sem movimento não aparecem no mapa. */
    fun calcular(
        lancamentos: List<Lancamento>,
        periodo: Periodo,
    ): Map<Id, ResumoConta> =
        lancamentos
            .filter { periodo.contem(it.data) }
            .groupBy { it.contaId }
            .mapValues { (conta, ls) -> ls.fold(ResumoConta(conta)) { r, l -> r + doLancamento(l) } }

    /** Consolidado de todas as contas (US5-5). */
    fun consolidar(resumos: Collection<ResumoConta>): ResumoConta = resumos.fold(ResumoConta("")) { a, b -> a + b }

    private fun doLancamento(l: Lancamento): ResumoConta =
        if (l.ehTransferencia) {
            ResumoConta(l.contaId, recebidas = TransferenciaRule.recebido(l), enviadas = TransferenciaRule.enviado(l), quantidade = 1)
        } else {
            ResumoConta(l.contaId, entradas = l.entrada, saidas = l.saida, quantidade = 1)
        }
}
