package br.app.contacerta.data.sync

import br.app.contacerta.data.db.dao.SyncLocalDao
import br.app.contacerta.data.db.entity.LancamentoEntity

/** Monta os lotes de registros locais que ainda não foram enviados. */
internal class FilaDeEnvioSync(
    private val local: SyncLocalDao,
) {
    /** Próximo lote da [tabela], com até [SyncEngine.LOTE] registros (mais os pares de transferência). */
    suspend fun proximoLote(tabela: TabelaSync): List<PendenteSync> =
        when (tabela) {
            TabelaSync.GRUPOS ->
                local.gruposPendentes(SyncEngine.LOTE).map { e ->
                    PendenteSync(CodecSync.json(e), nomeAtivo(e.nomeNorm, e.deletedAt), id = e.id) { local.grupoEnviado(e.id, e.updatedAt) }
                }
            TabelaSync.CONTAS ->
                local.contasPendentes(SyncEngine.LOTE).map { e ->
                    PendenteSync(CodecSync.json(e), nomeAtivo(e.nomeNorm, e.deletedAt), id = e.id) { local.contaEnviada(e.id, e.updatedAt) }
                }
            TabelaSync.CATEGORIAS ->
                local.categoriasPendentes(SyncEngine.LOTE).map { e ->
                    PendenteSync(CodecSync.json(e), nomeAtivo(e.nomeNorm, e.deletedAt), id = e.id) {
                        local.categoriaEnviada(e.id, e.updatedAt)
                    }
                }
            TabelaSync.SUBCATEGORIAS ->
                local.subcategoriasPendentes(SyncEngine.LOTE).map { e ->
                    PendenteSync(CodecSync.json(e), nomeAtivo(e.nomeNorm, e.deletedAt), e.categoriaId, e.id) {
                        local.subcategoriaEnviada(e.id, e.updatedAt)
                    }
                }
            TabelaSync.LANCAMENTOS ->
                lancamentosComPares().map { e ->
                    PendenteSync(CodecSync.json(e), id = e.id) { local.lancamentoEnviado(e.id, e.updatedAt) }
                }
            TabelaSync.CONFIG_USUARIO ->
                local.configPendente().map { e ->
                    PendenteSync(CodecSync.json(e), id = "config") { local.configEnviada(e.updatedAt) }
                }
        }

    /** Exclusão nunca é mesclada por nome. */
    private fun nomeAtivo(
        nomeNorm: String,
        excluidoEm: Long?,
    ): String? = nomeNorm.takeIf { excluidoEm == null }

    /** Pendentes mais o outro lado de cada transferência, para o par ir no mesmo lote (FR-001a). */
    private suspend fun lancamentosComPares(): List<LancamentoEntity> {
        val lote = local.lancamentosPendentes(SyncEngine.LOTE)
        val porId = LinkedHashMap<String, LancamentoEntity>()
        lote.forEach { porId[it.id] = it }
        lote.mapNotNull { it.transferenciaId }.distinct().forEach { tid -> local.ladosDoPar(tid).forEach { porId.putIfAbsent(it.id, it) } }
        return porId.values.toList()
    }
}
