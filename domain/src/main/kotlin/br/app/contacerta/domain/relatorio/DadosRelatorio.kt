package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import kotlinx.datetime.LocalDate

/**
 * O que o relatório precisa: os lançamentos do [periodo], os do período anterior ([anteriores] nulo quando não há
 * anterior), os já criados depois de [hoje] ([futuros]) e os mais recentes de cada repetição ativa ([repetindo]).
 */
data class DadosRelatorio(
    val periodo: Periodo,
    val hoje: LocalDate,
    val lancamentos: List<Lancamento>,
    val anteriores: List<Lancamento>?,
    val futuros: List<Lancamento>,
    val repetindo: List<Lancamento>,
    val nomesContas: Map<Id, String>,
    val nomesCategorias: Map<Id, String>,
)
