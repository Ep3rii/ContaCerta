package br.app.contacerta.domain.repo

import br.app.contacerta.domain.model.ConfigUsuario
import kotlinx.coroutines.flow.Flow

/** Metas 50/30/20 (sincronizáveis). */
interface ConfigRepository {
    /** Configuração atual do usuário (metas 50/30/20); emite de novo a cada alteração. */
    fun observar(): Flow<ConfigUsuario>

    /** Grava a configuração do usuário (sincronizada com a nuvem). */
    suspend fun salvar(config: ConfigUsuario)
}
