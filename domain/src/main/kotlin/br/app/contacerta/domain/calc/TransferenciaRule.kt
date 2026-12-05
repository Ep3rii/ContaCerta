package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoLancamento

/**
 * Regras de transferência do data-model:
 * - **T1** (FR-008): é transferência se tiver valor de transferência de entrada/saída ou se a categoria for
 *   do tipo transferência (vale mesmo se a categoria for renomeada).
 * - **T2**: numa transferência, recebido = `transf_entrada` + `entrada` e enviado = `transf_saida` + `saida`
 *   (divergência D1 em relação ao protótipo — docs/referencia/README.md).
 * - **L1**: tipo derivado do lançamento.
 */
object TransferenciaRule {
    /** Regra T1 aplicada a um lançamento e à sua categoria. */
    fun ehTransferencia(
        lancamento: Lancamento,
        categoria: Categoria?,
    ): Boolean =
        lancamento.transfEntrada.isPositive ||
            lancamento.transfSaida.isPositive ||
            categoria?.tipo == TipoCategoria.TRANSFERENCIA

    /** Regra T2: valor recebido por transferência (zero para lançamentos comuns). */
    fun recebido(lancamento: Lancamento): Money =
        if (lancamento.ehTransferencia) lancamento.transfEntrada + lancamento.entrada else Money.ZERO

    /** Regra T2: valor enviado por transferência (zero para lançamentos comuns). */
    fun enviado(lancamento: Lancamento): Money = if (lancamento.ehTransferencia) lancamento.transfSaida + lancamento.saida else Money.ZERO

    /** Regra L1: `MISTO` só ocorre quando entrada e saída estão preenchidas (importação). */
    fun tipoDerivado(
        entrada: Money,
        saida: Money,
        ehTransferencia: Boolean,
    ): TipoLancamento =
        when {
            ehTransferencia -> TipoLancamento.TRANSFERENCIA
            entrada.isPositive && saida.isPositive -> TipoLancamento.MISTO
            entrada.isPositive -> TipoLancamento.ENTRADA
            else -> TipoLancamento.SAIDA
        }

    /** Devolve o lançamento com `eh_transferencia` (T1) e `tipo` (L1) calculados. */
    fun materializar(
        lancamento: Lancamento,
        categoria: Categoria?,
    ): Lancamento {
        val eh = ehTransferencia(lancamento, categoria)
        return lancamento.copy(ehTransferencia = eh, tipo = tipoDerivado(lancamento.entrada, lancamento.saida, eh))
    }
}
