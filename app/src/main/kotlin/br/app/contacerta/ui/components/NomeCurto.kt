package br.app.contacerta.ui.components

import br.app.contacerta.domain.calc.Periodo

/** "Novembro 2025": nome curto de um mês, como no cartão do Início e nos compromissos futuros. */
internal fun nomeCurto(mes: Periodo): String =
    if (mes.mes in
        1..Periodo.MESES.size
    ) {
        "${Periodo.MESES[mes.mes - 1]} ${mes.ano}"
    } else {
        mes.rotulo()
    }
