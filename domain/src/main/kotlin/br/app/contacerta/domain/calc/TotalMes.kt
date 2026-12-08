package br.app.contacerta.domain.calc

import br.app.contacerta.domain.model.Money

/** Receitas e despesas de um mês (1–12). */
data class TotalMes(
    val mes: Int,
    val receitas: Money,
    val despesas: Money,
)
