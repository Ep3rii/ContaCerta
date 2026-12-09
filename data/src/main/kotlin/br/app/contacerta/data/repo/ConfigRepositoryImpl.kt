package br.app.contacerta.data.repo

import android.database.sqlite.SQLiteException
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.entity.ConfigUsuarioEntity
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.repo.ConfigRepository
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Metas da regra 50/30/20 (data-model.md › `config_usuario`), uma linha por usuário, sincronizável
 * (`dirty = true` a cada alteração). Sem linha gravada, valem as metas padrão 50/30/20.
 */
class ConfigRepositoryImpl(
    private val db: ContaCertaDatabase,
    private val meta: MetadadosEscrita,
) : ConfigRepository {
    override fun observar(): Flow<ConfigUsuario> =
        db.configUsuarioDao().observar().map { e ->
            e?.let {
                ConfigUsuario(
                    it.metaNecessidadesPct,
                    it.metaDesejosPct,
                    it.metaFuturoPct,
                    it.nomeNecessidades,
                    it.nomeDesejos,
                    it.nomeFuturo,
                )
            } ?: ConfigUsuario()
        }

    /** @throws IllegalArgumentException se as metas não somarem 100% (US6-5) ou um nome for inválido. */
    override suspend fun salvar(config: ConfigUsuario) {
        require(config.valida) { "Metas inválidas: $config; esperado soma de 100" }
        try {
            val atual = db.configUsuarioDao().obter()
            val agora = meta.agora()
            db.configUsuarioDao().upsert(
                ConfigUsuarioEntity(
                    metaNecessidadesPct = config.metaNecessidadesPct,
                    metaDesejosPct = config.metaDesejosPct,
                    metaFuturoPct = config.metaFuturoPct,
                    nomeNecessidades = config.nomeNecessidades,
                    nomeDesejos = config.nomeDesejos,
                    nomeFuturo = config.nomeFuturo,
                    createdAt = atual?.createdAt ?: agora,
                    updatedAt = agora,
                    deviceId = meta.deviceId(),
                    dirty = true,
                    serverRevision = atual?.serverRevision,
                ),
            )
        } catch (e: SQLiteException) {
            throw FalhaDeGravacaoException(e)
        }
    }
}
