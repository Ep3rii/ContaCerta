package br.app.contacerta.data.sync

import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.domain.sync.DecisaoPull
import br.app.contacerta.domain.sync.RegrasSync
import br.app.contacerta.domain.sync.Versao
import kotlinx.serialization.json.JsonObject

/** Aplica no banco os registros recebidos da nuvem. */
internal class AplicadorDeRecebidos(
    private val db: ContaCertaDatabase,
    private val meta: MetadadosEscrita,
) {
    /** Grava o registro recebido, se vencer. Retorna `true` se uma exclusão local precisa ser reenviada. */
    suspend fun aplicar(
        tabela: TabelaSync,
        j: JsonObject,
    ): Boolean {
        val id = CodecSync.id(j)
        return when (tabela) {
            TabelaSync.GRUPOS ->
                aplicar(CodecSync.grupo(j), db.grupoDao().obter(id), GrupoEntity::versao, {
                    it.dirty
                }, { e, t -> e.copy(dirty = true, updatedAt = t) }) {
                    db.grupoDao().upsert(it)
                }
            TabelaSync.CONTAS ->
                aplicar(CodecSync.conta(j), db.contaDao().obter(id), ContaEntity::versao, {
                    it.dirty
                }, { e, t -> e.copy(dirty = true, updatedAt = t) }) {
                    db.contaDao().upsert(it)
                }
            TabelaSync.CATEGORIAS ->
                aplicar(CodecSync.categoria(j), db.categoriaDao().obter(id), CategoriaEntity::versao, {
                    it.dirty
                }, { e, t -> e.copy(dirty = true, updatedAt = t) }) {
                    db.categoriaDao().upsert(it)
                }
            TabelaSync.SUBCATEGORIAS ->
                aplicar(
                    CodecSync.subcategoria(j),
                    db.subcategoriaDao().obter(id),
                    SubcategoriaEntity::versao,
                    { it.dirty },
                    { e, t -> e.copy(dirty = true, updatedAt = t) },
                ) { db.subcategoriaDao().upsert(it) }
            TabelaSync.LANCAMENTOS ->
                aplicar(
                    CodecSync.lancamento(j),
                    db.lancamentoDao().obter(id),
                    LancamentoEntity::versao,
                    { it.dirty },
                    { e, t -> e.copy(dirty = true, updatedAt = t) },
                ) { db.lancamentoDao().upsert(it) }
            TabelaSync.CONFIG_USUARIO -> {
                val remoto = CodecSync.config(j)
                val atual = db.configUsuarioDao().obter()
                val versaoLocal = atual?.let { Versao(it.updatedAt, it.deviceId, it.deletedAt != null) }
                val decisao =
                    RegrasSync.decidir(
                        versaoLocal,
                        atual?.dirty == true,
                        Versao(
                            remoto.updatedAt,
                            remoto.deviceId,
                            remoto.deletedAt != null,
                        ),
                    )
                if (decisao != DecisaoPull.MANTER_LOCAL) db.configUsuarioDao().upsert(remoto)
                false
            }
        }
    }

    /**
     * Aplica um registro recebido com a regra LWW. Se o registro está excluído aqui e chega ativo da nuvem (a
     * exclusão perdeu pelo relógio), o tombstone vence: ele é reemitido com `updated_at` posterior ao remoto e
     * reenviado no mesmo ciclo, para todos os aparelhos convergirem para "excluído" (FR-030).
     */
    private suspend fun <E> aplicar(
        remoto: E,
        atual: E?,
        versao: (E) -> Versao,
        pendente: (E) -> Boolean,
        reemitir: (E, Long) -> E,
        gravar: suspend (E) -> Unit,
    ): Boolean {
        val vRemota = versao(remoto)
        val vLocal = atual?.let(versao)
        if (atual != null && vLocal?.excluido == true && !vRemota.excluido) {
            gravar(reemitir(atual, maxOf(meta.agora(), vRemota.updatedAt + 1)))
            return true
        }
        when (RegrasSync.decidir(vLocal, atual?.let(pendente) ?: false, vRemota)) {
            DecisaoPull.INSERIR, DecisaoPull.SUBSTITUIR -> gravar(remoto)
            DecisaoPull.MANTER_LOCAL -> Unit
        }
        return false
    }
}

private fun GrupoEntity.versao(): Versao = Versao(updatedAt, deviceId, deletedAt != null)

private fun ContaEntity.versao(): Versao = Versao(updatedAt, deviceId, deletedAt != null)

private fun CategoriaEntity.versao(): Versao = Versao(updatedAt, deviceId, deletedAt != null)

private fun SubcategoriaEntity.versao(): Versao = Versao(updatedAt, deviceId, deletedAt != null)

private fun LancamentoEntity.versao(): Versao = Versao(updatedAt, deviceId, deletedAt != null)
