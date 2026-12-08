package br.app.contacerta.domain.repo

import br.app.contacerta.domain.model.Preferencias
import kotlinx.coroutines.flow.Flow

/** Preferências deste aparelho (nunca sincronizadas). */
interface PreferenciasRepository {
    /** Preferências atuais deste aparelho; emite de novo a cada alteração. */
    val preferencias: Flow<Preferencias>

    /** Aplica [transformacao] às preferências atuais e grava o resultado de forma atômica. */
    suspend fun atualizar(transformacao: (Preferencias) -> Preferencias)
}
