package br.app.contacerta.ui.lancamentos

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao

/** Critérios da consulta que, ao mudar, recarregam a lista paginada. */
internal data class Consulta(
    val filtro: FiltroLancamentos,
    val ordenacao: Ordenacao,
    val periodo: Periodo,
)
