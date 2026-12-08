package br.app.contacerta.data.sync

import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.dao.SyncLocalDao
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.data.log.RegistroDeEventos
import kotlinx.serialization.json.JsonObject

/** Mescla por nome (FR-030a): o cadastro da nuvem vence, e as referências locais passam a apontar para ele. */
internal class MesclaPorNome(
    private val db: ContaCertaDatabase,
    private val remoto: RemotoSync,
    private val meta: MetadadosEscrita,
) {
    private val local: SyncLocalDao get() = db.syncLocalDao()

    /** Mescla os cadastros do lote cujo nome já existe ativo na nuvem. Retorna `false` se nenhum foi mesclado. */
    suspend fun mesclarConflitos(
        tabela: TabelaSync,
        lote: List<PendenteSync>,
    ): Boolean {
        if (!tabela.temNomeUnico) return false
        var mesclou = false
        for ((p, nome) in lote.mapNotNull { p -> p.nomeNorm?.let { p to it } }) {
            val existente = remoto.buscarAtivoPorNome(tabela, nome, p.categoriaId)
            if (existente != null && CodecSync.id(existente) != p.id) {
                mesclar(tabela, p.id, existente)
                mesclou = true
            }
        }
        return mesclou
    }

    private suspend fun mesclar(
        tabela: TabelaSync,
        idLocal: String,
        remotoJson: JsonObject,
    ) {
        val idRemoto = CodecSync.id(remotoJson)
        val agora = meta.agora()
        val aparelho = meta.deviceId()
        db.withTransaction {
            when (tabela) {
                TabelaSync.GRUPOS -> {
                    db.grupoDao().upsert(CodecSync.grupo(remotoJson))
                    local.reapontarGrupoEmLancamentos(idLocal, idRemoto, agora, aparelho)
                    local.reapontarGrupoEmCategorias(idLocal, idRemoto, agora, aparelho)
                    local.apagarGrupo(idLocal)
                }
                TabelaSync.CONTAS -> {
                    db.contaDao().upsert(CodecSync.conta(remotoJson))
                    local.reapontarConta(idLocal, idRemoto, agora, aparelho)
                    local.apagarConta(idLocal)
                }
                TabelaSync.CATEGORIAS -> {
                    db.categoriaDao().upsert(CodecSync.categoria(remotoJson))
                    local.reapontarCategoriaEmLancamentos(idLocal, idRemoto, agora, aparelho)
                    local.reapontarCategoriaEmSubcategorias(idLocal, idRemoto, agora, aparelho)
                    local.apagarCategoria(idLocal)
                }
                TabelaSync.SUBCATEGORIAS -> {
                    db.subcategoriaDao().upsert(CodecSync.subcategoria(remotoJson))
                    local.reapontarSubcategoria(idLocal, idRemoto, agora, aparelho)
                    local.apagarSubcategoria(idLocal)
                }
                TabelaSync.LANCAMENTOS, TabelaSync.CONFIG_USUARIO -> Unit
            }
        }
        RegistroDeEventos.informacao("cadastro_mesclado_por_nome", null, "tabela" to tabela.nome)
    }
}
