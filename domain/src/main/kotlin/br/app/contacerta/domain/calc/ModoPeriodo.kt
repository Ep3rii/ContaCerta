package br.app.contacerta.domain.calc

import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Tamanho do período escolhido nos relatórios (spec 003). */
enum class ModoPeriodo { SEMANA, MES, ANO, TUDO, PERSONALIZADO }
