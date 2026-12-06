package br.app.contacerta.data.repo

import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResumoConta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.repo.ResumoContasRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Implementação em SQL (research R11) das regras C1 e S1; o `ContaResumoDaoTest` compara com o domínio. */
class ResumoContasRepositoryImpl(
    private val db: ContaCertaDatabase,
) : ResumoContasRepository {
    override fun observarResumoPorConta(periodo: Periodo): Flow<Map<Id, ResumoConta>> {
        val intervalo = periodo.intervalo()
        val inicio = intervalo?.start?.toEpochDays()?.toInt() ?: Int.MIN_VALUE
        val fim = intervalo?.endInclusive?.toEpochDays()?.toInt() ?: Int.MAX_VALUE
        return db.contaResumoDao().observarResumoPorConta(inicio, fim).map { linhas ->
            linhas.associate {
                it.contaId to
                    ResumoConta(it.contaId, Money(it.entradas), Money(it.saidas), Money(it.recebidas), Money(it.enviadas), it.quantidade)
            }
        }
    }

    override fun observarSaldos(hoje: LocalDate): Flow<Map<Id, Money>> =
        db.contaResumoDao().observarSaldos(hoje.toEpochDays().toInt()).map { linhas -> linhas.associate { it.id to Money(it.saldo) } }
}
