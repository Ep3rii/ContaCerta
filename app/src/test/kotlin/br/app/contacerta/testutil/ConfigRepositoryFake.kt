package br.app.contacerta.testutil

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Metas da regra 50/30/20 em memória. */
class ConfigRepositoryFake : br.app.contacerta.domain.repo.ConfigRepository {
    val config = MutableStateFlow(br.app.contacerta.domain.model.ConfigUsuario())

    override fun observar(): Flow<br.app.contacerta.domain.model.ConfigUsuario> = config

    override suspend fun salvar(config: br.app.contacerta.domain.model.ConfigUsuario) {
        require(config.valida)
        this.config.value = config
    }
}
