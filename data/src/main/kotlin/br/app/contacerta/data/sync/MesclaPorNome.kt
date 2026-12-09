package br.app.contacerta.data.sync

import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.dao.SyncLocalDao
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.data.log.RegistroDeEventos
import kotlinx.serialization.json.JsonObject

/**
 * Une cadastros com o mesmo nome (FR-011). As referências passam para o que fica, e o que sai é apagado; se o outro lado
 * já o conhece, ele é marcado como excluído, para não voltar por outro aparelho.
 */
internal class MesclaPorNome(
    private val db: ContaCertaDatabase,
    private val remoto: RemotoSync,
    private val meta: MetadadosEscrita,
) {
    private val local: SyncLocalDao get() = db.syncLocalDao()

    /** Une os cadastros do lote que repetem um nome, do outro lado ou no próprio lote. `false` se nenhum foi unido. */
    suspend fun mesclarConflitos(
        tabela: TabelaSync,
        lote: List<PendenteSync>,
    ): Boolean {
        if (!tabela.temNomeUnico) return false
        val comNome = lote.filter { it.nomeNorm != null }
        val uniu = comNome.count { unirAoRemoto(tabela, it) } > 0
        return uniu || unirRepetidosDoLote(tabela, comNome)
    }

    private suspend fun unirAoRemoto(
        tabela: TabelaSync,
        pendente: PendenteSync,
    ): Boolean {
        val existente = remoto.buscarAtivoPorNome(tabela, requireNotNull(pendente.nomeNorm), pendente.categoriaId) ?: return false
        val idRemoto = CodecSync.id(existente)
        if (idRemoto == pendente.id) return false
        // Os dois lados conhecem os dois cadastros: fica o de menor id, a mesma escolha em qualquer aparelho.
        if (remoto.obter(tabela, pendente.id) != null && pendente.id < idRemoto) {
            unir(tabela, sai = idRemoto, fica = pendente.id)
        } else {
            gravarRecebido(tabela, existente)
            if (tabela == TabelaSync.CONTAS) manterSaldoInicial(pendente.id, idRemoto)
            unir(tabela, sai = pendente.id, fica = idRemoto)
        }
        return true
    }

    /** Cadastros novos que só passaram a coincidir aqui, como subcategorias iguais de categorias que se juntaram. */
    private suspend fun unirRepetidosDoLote(
        tabela: TabelaSync,
        lote: List<PendenteSync>,
    ): Boolean {
        val repetidos = lote.groupBy { it.nomeNorm to it.categoriaId }.values.filter { it.size > 1 }
        repetidos.forEach { iguais ->
            val fica = iguais.minOf { it.id }
            iguais.filter { it.id != fica }.forEach { unir(tabela, it.id, fica) }
        }
        return repetidos.isNotEmpty()
    }

    private suspend fun gravarRecebido(
        tabela: TabelaSync,
        json: JsonObject,
    ) {
        when (tabela) {
            TabelaSync.GRUPOS -> db.grupoDao().upsert(CodecSync.grupo(json))
            TabelaSync.CONTAS -> db.contaDao().upsert(CodecSync.conta(json))
            TabelaSync.CATEGORIAS -> db.categoriaDao().upsert(CodecSync.categoria(json))
            TabelaSync.SUBCATEGORIAS -> db.subcategoriaDao().upsert(CodecSync.subcategoria(json))
            TabelaSync.LANCAMENTOS, TabelaSync.CONFIG_USUARIO -> Unit
        }
    }

    /** Conta igual nos dois lados, com saldo inicial só neste aparelho: o saldo não pode sumir ao ligar. */
    private suspend fun manterSaldoInicial(
        idLocal: String,
        idRemoto: String,
    ) {
        val daqui = db.contaDao().obter(idLocal) ?: return
        val recebida = db.contaDao().obter(idRemoto) ?: return
        if (recebida.saldoInicial != 0L || daqui.saldoInicial == 0L) return
        val agora = maxOf(meta.agora(), recebida.updatedAt + 1)
        db.contaDao().upsert(recebida.copy(saldoInicial = daqui.saldoInicial, updatedAt = agora, deviceId = meta.deviceId(), dirty = true))
    }

    private suspend fun unir(
        tabela: TabelaSync,
        sai: String,
        fica: String,
    ) {
        val conhecido = remoto.obter(tabela, sai)
        // A exclusão precisa ser mais nova que a versão do outro lado, mesmo com o relógio deste aparelho atrasado.
        val agora = maxOf(meta.agora(), (conhecido?.let(CodecSync::atualizadoEm) ?: 0) + 1)
        val aparelho = meta.deviceId()
        db.withTransaction {
            when (tabela) {
                TabelaSync.GRUPOS -> {
                    local.reapontarGrupoEmLancamentos(sai, fica, agora, aparelho)
                    local.reapontarGrupoEmCategorias(sai, fica, agora, aparelho)
                    if (conhecido == null) local.apagarGrupo(sai) else local.excluirGrupo(sai, agora, aparelho)
                }
                TabelaSync.CONTAS -> {
                    local.reapontarConta(sai, fica, agora, aparelho)
                    if (conhecido == null) local.apagarConta(sai) else local.excluirConta(sai, agora, aparelho)
                }
                TabelaSync.CATEGORIAS -> {
                    local.reapontarCategoriaEmLancamentos(sai, fica, agora, aparelho)
                    local.reapontarCategoriaEmSubcategorias(sai, fica, agora, aparelho)
                    if (conhecido == null) local.apagarCategoria(sai) else local.excluirCategoria(sai, agora, aparelho)
                }
                TabelaSync.SUBCATEGORIAS -> {
                    local.reapontarSubcategoria(sai, fica, agora, aparelho)
                    if (conhecido == null) local.apagarSubcategoria(sai) else local.excluirSubcategoria(sai, agora, aparelho)
                }
                TabelaSync.LANCAMENTOS, TabelaSync.CONFIG_USUARIO -> Unit
            }
        }
        RegistroDeEventos.informacao("cadastro_mesclado_por_nome", null, "tabela" to tabela.nome)
    }
}
