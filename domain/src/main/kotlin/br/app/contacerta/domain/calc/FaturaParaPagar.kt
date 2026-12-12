package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.TipoConta
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * Fatura para lembrar no Início (spec 017, E3): a fechada com algo a pagar que vence primeiro, em até [DIAS] dias ou já
 * vencida, entre os cartões de crédito ativos.
 */
data class FaturaParaPagar(
    val cartao: Conta,
    val fatura: Fatura,
    /** Dias até o vencimento; negativo quando já venceu. */
    val diasParaVencer: Int,
) {
    companion object {
        const val DIAS = 5

        /** A fatura mais urgente, ou `null` se nenhuma pede atenção agora. */
        fun proxima(
            contas: List<Conta>,
            lancamentos: List<Lancamento>,
            hoje: LocalDate,
        ): FaturaParaPagar? =
            contas
                .filter { it.tipo == TipoConta.CARTAO_CREDITO && !it.arquivada }
                .flatMap { cartao ->
                    FaturasDoCartao.calcular(cartao, lancamentos, hoje)
                        .filter { it.situacao == SituacaoFatura.FECHADA && it.falta.isPositive }
                        .map { FaturaParaPagar(cartao, it, hoje.daysUntil(it.vencimento)) }
                }.filter { it.diasParaVencer <= DIAS }
                .minByOrNull { it.fatura.vencimento }
    }
}
