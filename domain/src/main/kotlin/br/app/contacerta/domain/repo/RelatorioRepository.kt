package br.app.contacerta.domain.repo

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.Lancamento
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Lançamentos que o relatório completo usa (spec 014, US3 e US4). */
interface RelatorioRepository {
    /** Lançamentos ativos do [periodo], em ordem de data. */
    fun observarDoPeriodo(periodo: Periodo): Flow<List<Lancamento>>

    /** Lançamentos ativos com data depois de [data] (parcelas e compromissos já criados). */
    fun observarDepoisDe(data: LocalDate): Flow<List<Lancamento>>

    /** O mais recente de cada repetição ativa (os dois lados, numa transferência). */
    fun observarRepetindo(): Flow<List<Lancamento>>
}
