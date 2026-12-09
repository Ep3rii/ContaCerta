package br.app.contacerta.data.db.dao

import androidx.room.Dao
import androidx.room.Query

/** Lançamentos excluídos que ainda podem voltar. A exclusão é lógica: o registro continua no banco. */
@Dao
interface RecuperacaoDao {
    /** Ids dos lançamentos ativos. */
    @Query("SELECT id FROM lancamentos WHERE deleted_at IS NULL")
    suspend fun idsAtivos(): List<String>

    /** Regrava como alteração de agora os lançamentos ativos entre os [ids]. */
    @Query(
        "UPDATE lancamentos SET updated_at = :agora, device_id = :aparelho, dirty = 1 WHERE deleted_at IS NULL AND id IN (:ids)",
    )
    suspend fun confirmarAtivos(
        ids: List<String>,
        agora: Long,
        aparelho: String,
    )

    /** Exclusões por minuto, as mais recentes primeiro, sem as que têm um lançamento igual ativo (exclusão já desfeita). */
    @Query(
        "SELECT MAX(deleted_at) AS instante, COUNT(*) AS quantidade, MIN(descricao) AS exemplo FROM lancamentos " +
            "WHERE deleted_at IS NOT NULL AND NOT EXISTS (SELECT 1 FROM lancamentos a " +
            "WHERE a.deleted_at IS NULL AND a.dedupe_key = lancamentos.dedupe_key) " +
            "GROUP BY deleted_at / 60000 ORDER BY instante DESC LIMIT :limite",
    )
    suspend fun exclusoes(limite: Int): List<ExclusaoLinha>

    /** Reativa os lançamentos excluídos no mesmo minuto de [instante]. Devolve quantos voltaram. */
    @Query(
        "UPDATE lancamentos SET deleted_at = NULL, updated_at = :agora, device_id = :aparelho, dirty = 1 " +
            "WHERE deleted_at / 60000 = :instante / 60000 AND NOT EXISTS (SELECT 1 FROM lancamentos a " +
            "WHERE a.deleted_at IS NULL AND a.dedupe_key = lancamentos.dedupe_key)",
    )
    suspend fun reativar(
        instante: Long,
        agora: Long,
        aparelho: String,
    ): Int
}
