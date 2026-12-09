package br.app.contacerta.ui.contas

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResumoConta
import br.app.contacerta.domain.model.Money

/** Estado da aba Contas e do movimento por conta (US5-5). */
data class ContasUiState(
    val carregando: Boolean = true,
    val periodo: Periodo = Periodo.TODOS,
    val anos: List<Int> = emptyList(),
    val consolidado: ResumoConta = ResumoConta(""),
    val ativas: List<ItemConta> = emptyList(),
    val arquivadas: List<ItemConta> = emptyList(),
    val erro: Boolean = false,
) {
    /** Soma dos saldos das contas ativas, sem os cartões de crédito, como no Início. */
    val saldoTotal: Money get() = Money.sum(ativas.filter { it.conta.tipo.entraNoSaldoTotal }.map { it.saldo })
}
