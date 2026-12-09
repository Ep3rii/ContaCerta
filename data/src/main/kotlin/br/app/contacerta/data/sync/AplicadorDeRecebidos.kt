package br.app.contacerta.data.sync

import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ConfigUsuarioEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import br.app.contacerta.domain.sync.DecisaoPull
import br.app.contacerta.domain.sync.RegrasSync
import br.app.contacerta.domain.sync.Versao
import kotlinx.serialization.json.JsonObject

/** Aplica no banco os registros recebidos do outro lado, se forem mais recentes que os deste aparelho. */
internal class AplicadorDeRecebidos(
    private val db: ContaCertaDatabase,
) {
    /** Grava o registro recebido, se vencer. */
    suspend fun aplicar(
        tabela: TabelaSync,
        j: JsonObject,
    ) {
        val id = CodecSync.id(j)
        when (tabela) {
            TabelaSync.GRUPOS ->
                aplicar(CodecSync.grupo(j), db.grupoDao().obter(id), GrupoEntity::versao, { it.dirty }) { db.grupoDao().upsert(it) }
            TabelaSync.CONTAS ->
                aplicar(CodecSync.conta(j), db.contaDao().obter(id), ContaEntity::versao, { it.dirty }) { db.contaDao().upsert(it) }
            TabelaSync.CATEGORIAS ->
                aplicar(CodecSync.categoria(j), db.categoriaDao().obter(id), CategoriaEntity::versao, { it.dirty }) {
                    db.categoriaDao().upsert(it)
                }
            TabelaSync.SUBCATEGORIAS ->
                aplicar(CodecSync.subcategoria(j), db.subcategoriaDao().obter(id), SubcategoriaEntity::versao, { it.dirty }) {
                    db.subcategoriaDao().upsert(it)
                }
            TabelaSync.LANCAMENTOS ->
                aplicar(CodecSync.lancamento(j), db.lancamentoDao().obter(id), LancamentoEntity::versao, { it.dirty }) {
                    db.lancamentoDao().upsert(it)
                }
            TabelaSync.CONFIG_USUARIO ->
                aplicar(CodecSync.config(j), db.configUsuarioDao().obter(), ConfigUsuarioEntity::versao, { it.dirty }) {
                    db.configUsuarioDao().upsert(it)
                }
        }
    }

    private suspend fun <E> aplicar(
        remoto: E,
        atual: E?,
        versao: (E) -> Versao,
        pendente: (E) -> Boolean,
        gravar: suspend (E) -> Unit,
    ) {
        val decisao = RegrasSync.decidir(atual?.let(versao), atual?.let(pendente) ?: false, versao(remoto))
        if (decisao != DecisaoPull.MANTER_LOCAL) gravar(remoto)
    }
}

private fun GrupoEntity.versao(): Versao = Versao(updatedAt, deviceId, deletedAt != null)

private fun ContaEntity.versao(): Versao = Versao(updatedAt, deviceId, deletedAt != null)

private fun CategoriaEntity.versao(): Versao = Versao(updatedAt, deviceId, deletedAt != null)

private fun SubcategoriaEntity.versao(): Versao = Versao(updatedAt, deviceId, deletedAt != null)

private fun LancamentoEntity.versao(): Versao = Versao(updatedAt, deviceId, deletedAt != null)

private fun ConfigUsuarioEntity.versao(): Versao = Versao(updatedAt, deviceId, deletedAt != null)
