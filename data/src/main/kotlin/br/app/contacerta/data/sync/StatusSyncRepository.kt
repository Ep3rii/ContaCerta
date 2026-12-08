package br.app.contacerta.data.sync

import br.app.contacerta.data.db.ContaCertaDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Observa o [StatusSync] combinando o motor e o banco. */
class StatusSyncRepository(
    private val db: ContaCertaDatabase,
    private val engine: SyncEngine,
) {
    /** Estado atual, atualizado a cada gravação local e a cada ciclo. */
    val status: Flow<StatusSync> =
        combine(engine.emAndamento, db.syncDao().observarPendentes(), db.syncDao().observarLog()) { andamento, pendentes, log ->
            StatusSync(andamento, pendentes, log)
        }
}
