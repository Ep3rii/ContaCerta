package br.app.contacerta.data.repo

import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import br.app.contacerta.data.db.paraDominio
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.domain.calc.TransferenciaRule
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Subcategoria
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
    private val exclusao = ExclusaoCadastro(db, meta)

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

    override suspend fun carregarListaSugerida(bancos: Set<String>?) {
        val sugerida = ListaSugerida.gerar(bancos = bancos)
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
                    diaFechamento = conta.diaFechamento,
                    diaVencimento = conta.diaVencimento,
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
            db.manutencaoCadastrosDao().lancamentosDaCategoria(categoria.id).mapNotNull { e ->
                val m = TransferenciaRule.materializar(e.paraDominio(), categoria)
                if (m.ehTransferencia == e.ehTransferencia &&
                    m.tipo.name == e.tipo
                ) {
                    null
                } else {
                    e.copy(ehTransferencia = m.ehTransferencia, tipo = m.tipo.name)
                }
            }
        alterados.chunked(LANCAMENTOS_POR_LOTE).forEach { db.lancamentoDao().upsertTodos(it) }
    }

    override suspend fun contarUsos(
        tipo: TipoCadastro,
        id: Id,
    ): Int = exclusao.contarUsos(tipo, id)

    override suspend fun excluir(
        tipo: TipoCadastro,
        id: Id,
        destinoId: Id?,
    ): Unit = exclusao.excluir(tipo, id, destinoId)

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

    private fun validarNome(
        nome: String,
        max: Int,
    ): String {
        val limpo = nome.trim()
        require(limpo.isNotEmpty() && limpo.length <= max) { "Nome com ${limpo.length} caracteres: esperado de 1 a $max" }
        return limpo
    }
}

/** Evita transações e listas de parâmetros muito grandes. */
internal const val LANCAMENTOS_POR_LOTE = 500
