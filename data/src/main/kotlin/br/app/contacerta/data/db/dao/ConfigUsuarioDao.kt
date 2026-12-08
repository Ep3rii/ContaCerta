package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import br.app.contacerta.data.db.entity.ConfigUsuarioEntity
import kotlinx.coroutines.flow.Flow

/** Acesso à tabela `config_usuario`, que tem uma única linha (`id = 1`). */
@Dao
interface ConfigUsuarioDao {
    /** Observa a configuração do usuário; emite `null` enquanto ela ainda não foi gravada. */
    @Query("SELECT * FROM config_usuario WHERE id = 1")
    fun observar(): Flow<ConfigUsuarioEntity?>

    /** Lê a configuração do usuário uma vez; `null` se ainda não foi gravada. */
    @Query("SELECT * FROM config_usuario WHERE id = 1")
    suspend fun obter(): ConfigUsuarioEntity?

    /** Grava a configuração do usuário, criando ou substituindo a linha única. */
    @Upsert
    suspend fun upsert(config: ConfigUsuarioEntity)
}
