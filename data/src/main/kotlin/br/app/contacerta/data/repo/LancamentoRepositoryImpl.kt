package br.app.contacerta.data.repo

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.paraDominio
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.domain.calc.TransferenciaRule
import br.app.contacerta.domain.importacao.DedupeKey
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.novoIdAleatorio
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.domain.repo.LancamentoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Lançamentos no banco local. Em toda gravação materializa `tipo` e `eh_transferencia` (regras L1/T1),
 * `descricao_norm` e `dedupe_key` (regra I3), e marca `dirty = true` para sincronização.
 * Falhas do SQLite (ex.: armazenamento cheio) viram [FalhaDeGravacaoException].
 */
class LancamentoRepositoryImpl(
    private val db: ContaCertaDatabase,
    private val meta: MetadadosEscrita,
    private val novoId: () -> String = { novoIdAleatorio() },
) : LancamentoRepository {
    private val dao get() = db.lancamentoDao()

    override fun observarTodos(): Flow<List<Lancamento>> = dao.observarAtivos().map { l -> l.map { it.paraDominio() } }

    override suspend fun obter(id: Id): Lancamento? = dao.obter(id)?.takeIf { it.deletedAt == null }?.paraDominio()

    override suspend fun salvar(lancamento: Lancamento): Unit =
        gravar {
            db.withTransaction { dao.upsert(paraEntidade(lancamento)) }
        }

    override suspend fun salvarTransferencia(
        saida: Lancamento,
        entrada: Lancamento,
    ) {
        require(saida.transferenciaId != null && saida.transferenciaId == entrada.transferenciaId) {
            "Os dois lados precisam do mesmo transferenciaId"
        }
        gravar {
            db.withTransaction { dao.upsertTodos(listOf(paraEntidade(saida), paraEntidade(entrada))) }
        }
    }

    override suspend fun substituir(
        excluirIds: List<Id>,
        novos: List<Lancamento>,
    ): Unit =
        gravar {
            db.withTransaction {
                val agora = meta.agora()
                val aparelho = meta.deviceId()
                val alvos = excluirIds.mapNotNull { dao.obter(it) }.filter { it.deletedAt == null }
                dao.upsertTodos(alvos.map { it.copy(deletedAt = agora, updatedAt = agora, deviceId = aparelho, dirty = true) })
                dao.upsertTodos(novos.map { paraEntidade(it) })
            }
        }

    override suspend fun obterTransferencia(transferenciaId: Id): List<Lancamento> =
        dao.obterPorTransferencia(transferenciaId).filter { it.deletedAt == null }.map { it.paraDominio() }

    override suspend fun obterSerie(serieId: Id): List<Lancamento> =
        gravar { dao.obterPorSerie(serieId).filter { it.deletedAt == null }.map { it.paraDominio() } }

    override suspend fun obterRepetindo(): List<Lancamento> = gravar { dao.obterRepetindo().map { it.paraDominio() } }

    override suspend fun avancarRepeticao(
        origens: List<Id>,
        copias: List<Lancamento>,
    ): Boolean =
        gravar {
            db.withTransaction {
                val repetindo = origens.mapNotNull { dao.obter(it) }.filter { it.deletedAt == null && it.repetirDia != null }
                val podeCopiar = repetindo.size == origens.size && copias.all { dao.obter(it.id) == null }
                val agora = meta.agora()
                val aparelho = meta.deviceId()
                dao.upsertTodos(
                    repetindo.map {
                        it.copy(repetirDia = null, repetirAte = null, updatedAt = agora, deviceId = aparelho, dirty = true)
                    },
                )
                if (podeCopiar) dao.upsertTodos(copias.map { paraEntidade(it) })
                podeCopiar
            }
        }

    override suspend fun excluir(id: Id): List<Lancamento> =
        gravar {
            db.withTransaction {
                val alvo = dao.obter(id)?.takeIf { it.deletedAt == null } ?: return@withTransaction emptyList()
                val registros =
                    alvo.transferenciaId?.let { tid -> dao.obterPorTransferencia(tid).filter { it.deletedAt == null } }
                        ?: listOf(alvo)
                val agora = meta.agora()
                val aparelho = meta.deviceId()
                dao.upsertTodos(
                    registros.map {
                        it.copy(deletedAt = agora, updatedAt = agora, deviceId = aparelho, dirty = true)
                    },
                )
                registros.map { it.paraDominio() }
            }
        }

    override suspend fun desfazerExclusao(excluidos: List<Lancamento>): Unit =
        gravar {
            db.withTransaction {
                val entidades = excluidos.mapNotNull { dao.obter(it.id) }
                // Tombstone já enviado (dirty = false) nunca é reativado na nuvem: recria com novos ids.
                val jaEnviado = entidades.any { it.deletedAt != null && !it.dirty }
                if (!jaEnviado) {
                    val agora = meta.agora()
                    val aparelho = meta.deviceId()
                    dao.upsertTodos(
                        entidades.map {
                            it.copy(deletedAt = null, updatedAt = agora, deviceId = aparelho, dirty = true)
                        },
                    )
                } else {
                    val novoTransferenciaId = excluidos.firstOrNull()?.transferenciaId?.let { novoId() }
                    val idsNovos = excluidos.associate { it.id to novoId() }
                    excluidos.forEach { l ->
                        dao.upsert(
                            paraEntidade(
                                l.copy(
                                    id = idsNovos.getValue(l.id),
                                    transferenciaId =
                                        novoTransferenciaId ?: l.transferenciaId,
                                ),
                                novo = true,
                            ),
                        )
                    }
                }
            }
        }

    override suspend fun obterParcelamento(parcelamentoId: Id): List<Lancamento> =
        dao.obterParcelamento(parcelamentoId).map { it.paraDominio() }

    override suspend fun ultimaForma(): FormaTransacao? =
        dao.ultimaForma()?.let { f ->
            FormaTransacao.entries.firstOrNull { it.name == f }
        }

    private suspend fun paraEntidade(
        l: Lancamento,
        novo: Boolean = false,
    ): LancamentoEntity {
        val categoria = db.categoriaDao().obter(l.categoriaId)?.paraDominio()
        val materializado = TransferenciaRule.materializar(l, categoria)
        val nomeConta = db.contaDao().obter(l.contaId)?.nome ?: l.contaId
        val atual = if (novo) null else dao.obter(l.id)
        val agora = meta.agora()
        return LancamentoEntity(
            id = l.id,
            data = l.data.toEpochDays().toInt(),
            tipo = materializado.tipo.name,
            contaId = l.contaId,
            contaVinculadaId = l.contaVinculadaId,
            descricao = l.descricao,
            descricaoNorm = l.descricaoNorm,
            categoriaId = l.categoriaId,
            subcategoriaId = l.subcategoriaId,
            grupoId = l.grupoId,
            entrada = l.entrada.cents,
            saida = l.saida.cents,
            transfEntrada = l.transfEntrada.cents,
            transfSaida = l.transfSaida.cents,
            observacao = l.observacao,
            origem = l.origem.name,
            importacaoId = l.importacaoId,
            transferenciaId = l.transferenciaId,
            ehTransferencia = materializado.ehTransferencia,
            dedupeKey =
                DedupeKey.gerar(
                    l.data,
                    nomeConta,
                    l.descricao,
                    l.entrada,
                    l.saida,
                    l.transfEntrada,
                    l.transfSaida,
                ),
            createdAt = atual?.createdAt ?: agora,
            updatedAt = agora,
            deletedAt = null,
            deviceId = meta.deviceId(),
            dirty = true,
            serverRevision = atual?.serverRevision,
            repetirDia = l.repetirDia,
            repetirAte = l.repetirAte?.toEpochDays()?.toInt(),
            forma = l.forma?.name,
            modalidade = l.modalidade?.name,
            parcelamentoId = l.parcelamentoId,
            parcela = l.parcela,
            parcelas = l.parcelas,
            serieId = l.serieId,
        )
    }

    private suspend fun <T> gravar(bloco: suspend () -> T): T =
        try {
            bloco()
        } catch (e: SQLiteException) {
            throw FalhaDeGravacaoException(e)
        }
}
