package br.app.contacerta.data.repo

import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import br.app.contacerta.data.db.paraDominio
import br.app.contacerta.data.util.MetadadosEscrita
import br.app.contacerta.domain.calc.TransferenciaRule
import br.app.contacerta.domain.importacao.DedupeKey
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.repo.CadastroEmUsoException
import br.app.contacerta.domain.repo.CadastroRepository
import br.app.contacerta.domain.repo.NomeDuplicadoException
import br.app.contacerta.domain.repo.TipoCadastro
import br.app.contacerta.domain.seed.ListaSugerida
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Cadastros com nome único pela chave normalizada entre os não excluídos (FR-030a, regra U1).
 * Toda gravação marca `dirty = true` para sincronização.
 */
class CadastroRepositoryImpl(
    private val db: ContaCertaDatabase,
    private val meta: MetadadosEscrita,
) : CadastroRepository {
    override fun observarContas(): Flow<List<Conta>> =
        db.contaDao().observarAtivas().map { l ->
            l.map { it.paraDominio() }
        }

    override fun observarGrupos(): Flow<List<Grupo>> =
        db.grupoDao().observarAtivos().map { l ->
            l.map { it.paraDominio() }
        }

    override fun observarCategorias(): Flow<List<Categoria>> = db.categoriaDao().observarAtivas().map { l -> l.map { it.paraDominio() } }

    override fun observarSubcategorias(): Flow<List<Subcategoria>> =
        db.subcategoriaDao().observarAtivas().map { l -> l.map { it.paraDominio() } }

    override suspend fun carregarListaSugerida() {
        val sugerida = ListaSugerida.gerar()
        db.withTransaction {
            val idGrupoReal = mutableMapOf<String, String>()
            sugerida.grupos.forEach { g ->
                val existente = db.grupoDao().obterPorNome(g.nomeNorm)
                if (existente == null) salvarGrupo(g) else idGrupoReal[g.id] = existente.id
            }
            sugerida.contas.forEach { c -> if (db.contaDao().obterPorNome(c.nomeNorm) == null) salvarConta(c) }
            sugerida.categorias.forEach { c ->
                if (db.categoriaDao().obterPorNome(c.nomeNorm) == null) {
                    salvarCategoria(c.copy(grupoPadraoId = c.grupoPadraoId?.let { idGrupoReal[it] ?: it }))
                }
            }
        }
    }

    override suspend fun salvarConta(conta: Conta) {
        val nome = validarNome(conta.nome, Conta.NOME_MAX)
        db.withTransaction {
            val norm = conta.nomeNorm
            db.contaDao().obterPorNome(norm)?.let { if (it.id != conta.id) throw NomeDuplicadoException(nome) }
            val atual = db.contaDao().obter(conta.id)
            val agora = meta.agora()
            db.contaDao().upsert(
                ContaEntity(
                    id = conta.id,
                    nome = nome,
                    nomeNorm = norm,
                    tipo = conta.tipo.name,
                    saldoInicial = conta.saldoInicial.cents,
                    cor = conta.cor,
                    icone = conta.icone,
                    arquivada = conta.arquivada,
                    ordem = conta.ordem,
                    createdAt = atual?.createdAt ?: agora,
                    updatedAt = agora,
                    deviceId = meta.deviceId(),
                    serverRevision = atual?.serverRevision,
                ),
            )
        }
    }

    override suspend fun salvarGrupo(grupo: Grupo) {
        val nome = validarNome(grupo.nome, Grupo.NOME_MAX)
        db.withTransaction {
            val norm = grupo.nomeNorm
            db.grupoDao().obterPorNome(norm)?.let { if (it.id != grupo.id) throw NomeDuplicadoException(nome) }
            val atual = db.grupoDao().obter(grupo.id)
            val agora = meta.agora()
            db.grupoDao().upsert(
                GrupoEntity(
                    id = grupo.id,
                    nome = nome,
                    nomeNorm = norm,
                    faixa = grupo.faixa.name,
                    arquivado = grupo.arquivado,
                    ordem = grupo.ordem,
                    createdAt = atual?.createdAt ?: agora,
                    updatedAt = agora,
                    deviceId = meta.deviceId(),
                    serverRevision = atual?.serverRevision,
                ),
            )
        }
    }

    override suspend fun salvarCategoria(categoria: Categoria) {
        val nome = validarNome(categoria.nome, Categoria.NOME_MAX)
        db.withTransaction {
            val norm = categoria.nomeNorm
            db.categoriaDao().obterPorNome(norm)?.let { if (it.id != categoria.id) throw NomeDuplicadoException(nome) }
            val atual = db.categoriaDao().obter(categoria.id)
            val agora = meta.agora()
            db.categoriaDao().upsert(
                CategoriaEntity(
                    id = categoria.id,
                    nome = nome,
                    nomeNorm = norm,
                    tipo = categoria.tipo.name,
                    grupoPadraoId = categoria.grupoPadraoId,
                    arquivada = categoria.arquivada,
                    ordem = categoria.ordem,
                    createdAt = atual?.createdAt ?: agora,
                    updatedAt = agora,
                    deviceId = meta.deviceId(),
                    serverRevision = atual?.serverRevision,
                ),
            )
            if (atual != null && atual.tipo != categoria.tipo.name) recalcularTransferencias(categoria)
        }
    }

    /**
     * Regra T1 depois que o tipo da categoria muda: recalcula `eh_transferencia` e o tipo (L1) dos lançamentos
     * dela, em lote. São campos derivados: não marcam o lançamento para sincronizar (cada aparelho recalcula).
     */
    private suspend fun recalcularTransferencias(categoria: Categoria) {
        val alterados =
            manutencao.lancamentosDaCategoria(categoria.id).mapNotNull { e ->
                val m = TransferenciaRule.materializar(e.paraDominio(), categoria)
                if (m.ehTransferencia == e.ehTransferencia &&
                    m.tipo.name == e.tipo
                ) {
                    null
                } else {
                    e.copy(ehTransferencia = m.ehTransferencia, tipo = m.tipo.name)
                }
            }
        alterados.chunked(LOTE).forEach { db.lancamentoDao().upsertTodos(it) }
    }

    override suspend fun contarUsos(
        tipo: TipoCadastro,
        id: Id,
    ): Int = lancamentosDe(tipo, id).size

    override suspend fun excluir(
        tipo: TipoCadastro,
        id: Id,
        destinoId: Id?,
    ) {
        require(destinoId != id) { "O destino deve ser outro cadastro" }
        db.withTransaction {
            val afetados = lancamentosDe(tipo, id)
            val destinoObrigatorio = tipo != TipoCadastro.SUBCATEGORIA
            if (afetados.isNotEmpty() && destinoId == null && destinoObrigatorio) throw CadastroEmUsoException(afetados.size)
            val agora = meta.agora()
            val aparelho = meta.deviceId()
            val movidos = mover(tipo, id, destinoId, afetados)
            movidos.chunked(LOTE).forEach { lote ->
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
            TipoCadastro.CONTA -> moverConta(id, requireNotNull(destinoId), afetados)
            TipoCadastro.CATEGORIA -> moverCategoria(requireNotNull(destinoId), afetados)
            TipoCadastro.SUBCATEGORIA -> moverSubcategoria(destinoId, afetados)
            TipoCadastro.GRUPO -> {
                val destino =
                    requireNotNull(
                        db.grupoDao().obter(requireNotNull(destinoId))?.takeIf {
                            it.deletedAt == null
                        },
                    ) { "Grupo de destino inexistente" }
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
        val destino = requireNotNull(db.contaDao().obter(destinoId)?.takeIf { it.deletedAt == null }) { "Conta de destino inexistente" }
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
            ) { "Categoria de destino inexistente" }.paraDominio()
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
                ) { "Subcategoria de destino inexistente" }
            }
        return afetados.map { e ->
            require(destino == null || destino.categoriaId == e.categoriaId) { "A subcategoria de destino deve ser da mesma categoria" }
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

    override suspend fun reordenarContas(ids: List<Id>) {
        db.withTransaction {
            val agora = meta.agora()
            val aparelho = meta.deviceId()
            ids.forEachIndexed { i, id ->
                db.contaDao().obter(id)?.takeIf { it.ordem != i }?.let {
                    db.contaDao().upsert(it.copy(ordem = i, updatedAt = agora, deviceId = aparelho, dirty = true))
                }
            }
        }
    }

    override suspend fun salvarSubcategoria(subcategoria: Subcategoria) {
        val nome = validarNome(subcategoria.nome, Subcategoria.NOME_MAX)
        db.withTransaction {
            val norm = subcategoria.nomeNorm
            db.subcategoriaDao().obterPorNome(subcategoria.categoriaId, norm)?.let {
                if (it.id != subcategoria.id) throw NomeDuplicadoException(nome)
            }
            val atual = db.subcategoriaDao().obter(subcategoria.id)
            val agora = meta.agora()
            db.subcategoriaDao().upsert(
                SubcategoriaEntity(
                    id = subcategoria.id,
                    categoriaId = subcategoria.categoriaId,
                    nome = nome,
                    nomeNorm = norm,
                    arquivada = subcategoria.arquivada,
                    createdAt = atual?.createdAt ?: agora,
                    updatedAt = agora,
                    deviceId = meta.deviceId(),
                    serverRevision = atual?.serverRevision,
                ),
            )
        }
    }

    private val manutencao get() = db.manutencaoCadastrosDao()

    private fun validarNome(
        nome: String,
        max: Int,
    ): String {
        val limpo = nome.trim()
        require(limpo.isNotEmpty() && limpo.length <= max) { "O nome deve ter de 1 a $max caracteres" }
        return limpo
    }
}

private const val LOTE = 500
