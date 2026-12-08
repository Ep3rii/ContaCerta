package br.app.contacerta.data.repo

import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.dao.ManutencaoCadastrosDao
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.paraDominio
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.domain.calc.TransferenciaRule
import br.app.contacerta.domain.importacao.DedupeKey
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.repo.CadastroEmUsoException
import br.app.contacerta.domain.repo.TipoCadastro
import kotlinx.coroutines.flow.map

/** Exclui um cadastro, levando os lançamentos dele para o destino escolhido. */
internal class ExclusaoCadastro(
    private val db: ContaCertaDatabase,
    private val meta: MetadadosEscrita,
) {
    private val manutencao: ManutencaoCadastrosDao get() = db.manutencaoCadastrosDao()

    suspend fun contarUsos(
        tipo: TipoCadastro,
        id: Id,
    ): Int = lancamentosDe(tipo, id).size

    suspend fun excluir(
        tipo: TipoCadastro,
        id: Id,
        destinoId: Id?,
    ) {
        require(destinoId != id) { "Destino igual ao cadastro excluído ($id): esperado outro cadastro" }
        db.withTransaction {
            val afetados = lancamentosDe(tipo, id)
            val exigeDestino = tipo != TipoCadastro.SUBCATEGORIA
            if (afetados.isNotEmpty() && destinoId == null && exigeDestino) throw CadastroEmUsoException(afetados.size)
            val agora = meta.agora()
            val aparelho = meta.deviceId()
            val movidos = mover(tipo, id, destinoId, afetados)
            movidos.chunked(LANCAMENTOS_POR_LOTE).forEach { lote ->
                db.lancamentoDao().upsertTodos(lote.map { it.copy(updatedAt = agora, deviceId = aparelho, dirty = true) })
            }
            when (tipo) {
                TipoCadastro.CONTA ->
                    db.contaDao().obter(id)?.let {
                        db.contaDao().upsert(it.copy(deletedAt = agora, updatedAt = agora, deviceId = aparelho, dirty = true))
                    }
                TipoCadastro.CATEGORIA -> {
                    manutencao.excluirSubcategoriasDa(id, agora, aparelho)
                    db.categoriaDao().obter(id)?.let {
                        db.categoriaDao().upsert(it.copy(deletedAt = agora, updatedAt = agora, deviceId = aparelho, dirty = true))
                    }
                }
                TipoCadastro.SUBCATEGORIA ->
                    db.subcategoriaDao().obter(id)?.let {
                        db.subcategoriaDao().upsert(it.copy(deletedAt = agora, updatedAt = agora, deviceId = aparelho, dirty = true))
                    }
                TipoCadastro.GRUPO -> {
                    manutencao.trocarGrupoPadrao(id, destinoId, agora, aparelho)
                    db.grupoDao().obter(id)?.let {
                        db.grupoDao().upsert(it.copy(deletedAt = agora, updatedAt = agora, deviceId = aparelho, dirty = true))
                    }
                }
            }
        }
    }

    /** Lançamentos com o cadastro trocado pelo destino (e os campos derivados recalculados). */
    private suspend fun mover(
        tipo: TipoCadastro,
        id: Id,
        destinoId: Id?,
        afetados: List<LancamentoEntity>,
    ): List<LancamentoEntity> {
        if (afetados.isEmpty()) return afetados
        return when (tipo) {
            TipoCadastro.CONTA -> moverConta(id, destinoObrigatorio(tipo, destinoId), afetados)
            TipoCadastro.CATEGORIA -> moverCategoria(destinoObrigatorio(tipo, destinoId), afetados)
            TipoCadastro.SUBCATEGORIA -> moverSubcategoria(destinoId, afetados)
            TipoCadastro.GRUPO -> {
                val destino =
                    requireNotNull(
                        db.grupoDao().obter(destinoObrigatorio(tipo, destinoId))?.takeIf {
                            it.deletedAt == null
                        },
                    ) { "Grupo de destino $destinoId não encontrado entre os ativos" }
                afetados.map { it.copy(grupoId = destino.id) }
            }
        }
    }

    /** Troca a conta (e a conta vinculada) e recalcula a chave de duplicidade, que usa o nome da conta. */
    private suspend fun moverConta(
        id: Id,
        destinoId: Id,
        afetados: List<LancamentoEntity>,
    ): List<LancamentoEntity> {
        val destino =
            requireNotNull(
                db.contaDao().obter(destinoId)?.takeIf {
                    it.deletedAt == null
                },
            ) { "Conta de destino $destinoId não encontrada entre os ativos" }
        return afetados.map { e ->
            val movido =
                e.copy(
                    contaId = if (e.contaId == id) destino.id else e.contaId,
                    contaVinculadaId = if (e.contaVinculadaId == id) destino.id else e.contaVinculadaId,
                )
            val nomeConta = if (movido.contaId == destino.id) destino.nome else db.contaDao().obter(movido.contaId)?.nome ?: movido.contaId
            val l = movido.paraDominio()
            movido.copy(dedupeKey = DedupeKey.gerar(l.data, nomeConta, l.descricao, l.entrada, l.saida, l.transfEntrada, l.transfSaida))
        }
    }

    /** Troca a categoria, tira a subcategoria (que era da categoria antiga) e aplica a regra T1 da nova. */
    private suspend fun moverCategoria(
        destinoId: Id,
        afetados: List<LancamentoEntity>,
    ): List<LancamentoEntity> {
        val destino =
            requireNotNull(
                db.categoriaDao().obter(destinoId)?.takeIf {
                    it.deletedAt == null
                },
            ) { "Categoria de destino $destinoId não encontrada entre os ativos" }.paraDominio()
        return afetados.map { e ->
            val m = TransferenciaRule.materializar(e.paraDominio().copy(categoriaId = destino.id, subcategoriaId = null), destino)
            e.copy(categoriaId = destino.id, subcategoriaId = null, ehTransferencia = m.ehTransferencia, tipo = m.tipo.name)
        }
    }

    /** Troca a subcategoria por outra da mesma categoria, ou tira a subcategoria ([destinoId] nulo). */
    private suspend fun moverSubcategoria(
        destinoId: Id?,
        afetados: List<LancamentoEntity>,
    ): List<LancamentoEntity> {
        val destino =
            destinoId?.let {
                requireNotNull(
                    db.subcategoriaDao().obter(it)?.takeIf { s ->
                        s.deletedAt == null
                    },
                ) { "Subcategoria de destino $it não encontrada entre os ativos" }
            }
        return afetados.map { e ->
            require(destino == null || destino.categoriaId == e.categoriaId) {
                "Subcategoria de destino da categoria ${destino?.categoriaId}: esperado ${e.categoriaId}"
            }
            e.copy(subcategoriaId = destino?.id)
        }
    }

    private suspend fun lancamentosDe(
        tipo: TipoCadastro,
        id: Id,
    ): List<LancamentoEntity> =
        when (tipo) {
            TipoCadastro.CONTA -> manutencao.lancamentosDaConta(id)
            TipoCadastro.CATEGORIA -> manutencao.lancamentosDaCategoria(id)
            TipoCadastro.SUBCATEGORIA -> manutencao.lancamentosDaSubcategoria(id)
            TipoCadastro.GRUPO -> manutencao.lancamentosDoGrupo(id)
        }

    private fun destinoObrigatorio(
        tipo: TipoCadastro,
        destinoId: Id?,
    ): Id = requireNotNull(destinoId) { "Exclusão de $tipo em uso sem destino: esperado o id de outro cadastro" }
}
