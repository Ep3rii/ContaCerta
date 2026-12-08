package br.app.contacerta.domain.repo

import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResumoConta
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Movimento e saldo por conta (US5, FR-018), calculados no banco com as regras C1 e S1. */
interface ResumoContasRepository {
    /** Movimento de cada conta no [periodo]; contas sem movimento não aparecem. */
    fun observarResumoPorConta(periodo: Periodo): Flow<Map<Id, ResumoConta>>

    /** Saldo atual de cada conta até [hoje], inclusive (datas futuras ficam de fora). */
    fun observarSaldos(hoje: LocalDate): Flow<Map<Id, Money>>
}
