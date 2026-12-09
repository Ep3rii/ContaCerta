package br.app.contacerta.data.repo

import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.dao.ExclusaoLinha
import br.app.contacerta.data.escrita.MetadadosEscrita

/** Mostra e recupera lançamentos excluídos, inclusive os apagados por uma sincronização. */
class LancamentosExcluidos(
    private val db: ContaCertaDatabase,
    private val meta: MetadadosEscrita,
) {
    /** As exclusões mais recentes, agrupadas por minuto. */
    suspend fun listar(): List<ExclusaoLinha> = db.recuperacaoDao().exclusoes(LIMITE)

    /** Traz de volta o que foi excluído no mesmo minuto de [instante], com as contas e categorias que usava. */
    suspend fun recuperar(instante: Long): Int =
        db.withTransaction {
            val recuperados = db.recuperacaoDao().reativar(instante, meta.agora(), meta.deviceId())
            db.reparoDeReferenciasDao().reparar(meta.agora(), meta.deviceId())
            recuperados
        }

    private companion object {
        const val LIMITE = 50
    }
}
