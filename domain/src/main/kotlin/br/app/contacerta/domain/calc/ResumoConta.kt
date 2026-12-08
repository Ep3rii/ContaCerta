package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money

/**
 * Movimento de uma conta no período (regra C1, FR-018). Entradas e saídas não incluem transferências;
 * recebidas e enviadas seguem a regra T2 (valores de transferência + Entrada/Saída de lançamentos de transferência).
 */
data class ResumoConta(
    val contaId: Id,
    val entradas: Money = Money.ZERO,
    val saidas: Money = Money.ZERO,
    val recebidas: Money = Money.ZERO,
    val enviadas: Money = Money.ZERO,
    val quantidade: Int = 0,
) {
    /** Resultado do período: entradas − saídas (transferências ficam fora). */
    val resultado: Money get() = entradas - saidas

    /** Soma dois resumos (usado no consolidado de todas as contas). */
    operator fun plus(outro: ResumoConta): ResumoConta =
        copy(
            entradas = entradas + outro.entradas,
            saidas = saidas + outro.saidas,
            recebidas = recebidas + outro.recebidas,
            enviadas = enviadas + outro.enviadas,
            quantidade = quantidade + outro.quantidade,
        )
}
