package br.app.contacerta.domain.sync

/** Versão de um registro para a regra "última alteração vence" (research R7, contracts/sync-protocol.md). */
data class Versao(
    /** Instante da última alteração no aparelho que editou (epoch ms). */
    val updatedAt: Long,
    /** Aparelho que fez a última alteração (desempate). */
    val deviceId: String,
    /** `true` se o registro está excluído (tombstone). */
    val excluido: Boolean,
)
