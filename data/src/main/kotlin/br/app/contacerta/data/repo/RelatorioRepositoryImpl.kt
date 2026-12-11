package br.app.contacerta.data.repo

import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.paraDominio
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.repo.RelatorioRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Lançamentos do relatório completo, lidos direto do banco (spec 014). */
class RelatorioRepositoryImpl(
    db: ContaCertaDatabase,
) : RelatorioRepository {
    private val dao = db.lancamentoDao()

    override fun observarDoPeriodo(periodo: Periodo): Flow<List<Lancamento>> {
        val intervalo = periodo.intervalo()
        val inicio = intervalo?.start?.dia() ?: Int.MIN_VALUE
        val fim = intervalo?.endInclusive?.dia() ?: Int.MAX_VALUE
        return dao.observarEntre(inicio, fim).map { l -> l.map { it.paraDominio() } }
    }

    override fun observarDepoisDe(data: LocalDate): Flow<List<Lancamento>> =
        dao.observarEntre(data.dia() + 1, Int.MAX_VALUE).map { l -> l.map { it.paraDominio() } }

    override fun observarRepetindo(): Flow<List<Lancamento>> = dao.observarRepetindo().map { l -> l.map { it.paraDominio() } }

    private fun LocalDate.dia(): Int = toEpochDays().toInt()
}
