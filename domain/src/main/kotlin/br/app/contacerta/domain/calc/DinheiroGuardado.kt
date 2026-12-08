package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money

/**
 * Dinheiro guardado no período (spec 005, US2): o que entrou por transferência nas contas de Poupança e Investimento,
 * menos o que saiu. Conta só o lado dessas contas: mover dinheiro entre duas delas se anula, e uma planilha com os dois
 * lados da transferência não soma em dobro. Fica negativo quando a pessoa resgata mais do que guarda.
 */
object DinheiroGuardado {
    /** Soma em centavos sobre os [lancamentos] do [periodo]. */
    fun calcular(
        lancamentos: List<Lancamento>,
        periodo: Periodo,
        contas: List<Conta>,
    ): Money {
        val guardam = contas.filter { it.tipo.guardaDinheiro }.map { it.id }.toSet()
        return Money.sum(
            lancamentos
                .filter { it.contaId in guardam && periodo.contem(it.data) }
                .map { TransferenciaRule.recebido(it) - TransferenciaRule.enviado(it) },
        )
    }
}
