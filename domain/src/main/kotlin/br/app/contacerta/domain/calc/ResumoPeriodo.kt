package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money

/** Indicadores do período (FR-007). */
data class Resumo(
    val receitas: Money,
    val despesas: Money,
    val resultado: Money,
    val transferido: Money,
    val quantidade: Int,
) {
    companion object {
        /** Resumo sem lançamentos: todos os valores zerados e quantidade 0. */
        val VAZIO = Resumo(Money.ZERO, Money.ZERO, Money.ZERO, Money.ZERO, 0)
    }
}

/**
 * Regra R1: sobre os lançamentos do período, **incluindo datas futuras**: Receitas = Σ entrada e Despesas =
 * Σ saída dos lançamentos que não são transferência; Resultado = Receitas − Despesas; Transferido = Σ valor
 * recebido das transferências (regra T2); Quantidade = número de lançamentos (cada lado de uma
 * transferência conta 1, como na planilha).
 */
object ResumoPeriodo {
    /** Aplica a regra R1 aos [lancamentos] que caem em [periodo]; valores em centavos. */
    fun calcular(
        lancamentos: List<Lancamento>,
        periodo: Periodo,
    ): Resumo {
        var receitas = Money.ZERO
        var despesas = Money.ZERO
        var transferido = Money.ZERO
        var quantidade = 0
        for (l in lancamentos) {
            if (!periodo.contem(l.data)) continue
            quantidade++
            if (l.ehTransferencia) {
                transferido += TransferenciaRule.recebido(l)
            } else {
                receitas += l.entrada
                despesas += l.saida
            }
        }
        return Resumo(receitas, despesas, receitas - despesas, transferido, quantidade)
    }
}
