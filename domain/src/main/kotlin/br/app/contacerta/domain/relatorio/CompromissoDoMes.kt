package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.Money

/** O que ainda vai vencer num mês futuro: parcelas e lançamentos já criados mais as próximas repetições. */
data class CompromissoDoMes(
    val mes: Periodo,
    val aPagar: Money,
    val aReceber: Money,
)
