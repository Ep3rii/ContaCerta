package br.app.contacerta.domain.sync

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Subcategoria

/** Versão de um registro para a regra "última alteração vence" (research R7, contracts/sync-protocol.md). */
data class Versao(
    /** Instante da última alteração no aparelho que editou (epoch ms). */
    val updatedAt: Long,
    /** Aparelho que fez a última alteração (desempate). */
    val deviceId: String,
    /** `true` se o registro está excluído (tombstone). */
    val excluido: Boolean,
)

/** O que fazer com um registro recebido no pull. */
enum class DecisaoPull {
    /** Não existe localmente: inserir. */
    INSERIR,

    /** Substituir o local pelo remoto e marcar como enviado (`dirty = false`). */
    SUBSTITUIR,

    /** O local tem uma alteração mais nova ainda não enviada: manter e reenviar. */
    MANTER_LOCAL,
}

/**
 * Regras puras da sincronização:
 * - **LWW**: vence a maior `updated_at`; empate, o maior `device_id` (igual ao trigger `lww_guard` da nuvem).
 * - **Tombstone definitivo**: um registro excluído nunca volta a ficar ativo (FR-030).
 * - **Mescla por nome (FR-030a, U1)**: o cadastro da nuvem vence; as referências ao local são reapontadas.
 */
object RegrasSync {
    /** `true` se a versão [remota] vence a [local] pela regra LWW. */
    fun remotoVence(
        local: Versao,
        remota: Versao,
    ): Boolean = remota.updatedAt > local.updatedAt || (remota.updatedAt == local.updatedAt && remota.deviceId > local.deviceId)

    /** Decide como aplicar um registro recebido no pull (contracts/sync-protocol.md, passo 3). */
    fun decidir(
        local: Versao?,
        localPendente: Boolean,
        remota: Versao,
    ): DecisaoPull =
        when {
            local == null -> DecisaoPull.INSERIR
            !localPendente -> DecisaoPull.SUBSTITUIR
            remotoVence(local, remota) -> DecisaoPull.SUBSTITUIR
            else -> DecisaoPull.MANTER_LOCAL
        }

    /**
     * Exclusão depois de aplicar a decisão: se qualquer lado já está excluído, o resultado fica excluído —
     * mesmo quando a versão ativa venceria pelo LWW (o tombstone é definitivo).
     */
    fun excluidoApos(
        local: Versao?,
        remota: Versao,
    ): Boolean = remota.excluido || local?.excluido == true

    /** Reaponta as referências de um lançamento segundo o mapa `id local → id da nuvem` da mescla. */
    fun reapontar(
        l: Lancamento,
        mapa: Map<Id, Id>,
    ): Lancamento =
        l.copy(
            contaId = mapa[l.contaId] ?: l.contaId,
            contaVinculadaId = l.contaVinculadaId?.let { mapa[it] ?: it },
            categoriaId = mapa[l.categoriaId] ?: l.categoriaId,
            subcategoriaId = l.subcategoriaId?.let { mapa[it] ?: it },
            grupoId = mapa[l.grupoId] ?: l.grupoId,
        )

    /** Reaponta o grupo padrão de uma categoria. */
    fun reapontar(
        c: Categoria,
        mapa: Map<Id, Id>,
    ): Categoria = c.copy(grupoPadraoId = c.grupoPadraoId?.let { mapa[it] ?: it })

    /** Reaponta a categoria-mãe de uma subcategoria. */
    fun reapontar(
        s: Subcategoria,
        mapa: Map<Id, Id>,
    ): Subcategoria = s.copy(categoriaId = mapa[s.categoriaId] ?: s.categoriaId)

    /** `true` se a mescla muda alguma referência do lançamento (ele precisa ser reenviado). */
    fun afetado(
        l: Lancamento,
        mapa: Map<Id, Id>,
    ): Boolean = reapontar(l, mapa) != l
}
