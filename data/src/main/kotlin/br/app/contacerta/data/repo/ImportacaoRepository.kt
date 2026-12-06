package br.app.contacerta.data.repo

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.entity.CategoriaEntity
import br.app.contacerta.data.db.entity.ContaEntity
import br.app.contacerta.data.db.entity.GrupoEntity
import br.app.contacerta.data.db.entity.ImportacaoEntity
import br.app.contacerta.data.db.entity.LancamentoEntity
import br.app.contacerta.data.db.entity.SubcategoriaEntity
import br.app.contacerta.data.db.paraDominio
import br.app.contacerta.data.files.LeitorPlanilha
import br.app.contacerta.data.files.lerPlanilha
import br.app.contacerta.data.util.MetadadosEscrita
import br.app.contacerta.domain.importacao.DedupeKey
import br.app.contacerta.domain.importacao.EstadoAtual
import br.app.contacerta.domain.importacao.ImportacaoRegistrada
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.importacao.PlanoImportacao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Importação de planilhas (US4, FR-022–FR-023a). */
interface ImportacaoRepository {
    /** `true` se já existem lançamentos (o app pergunta "acrescentar" ou "substituir tudo" — US4-5). */
    suspend fun temLancamentos(): Boolean

    /**
     * Lê o [arquivo] e monta o plano (regras I1–I4) sem gravar nada. [aoProgredir] recebe as linhas lidas.
     * Cancelar a corrotina interrompe a leitura. @throws br.app.contacerta.data.files.ArquivoIlegivelException
     */
    suspend fun analisar(
        arquivo: File,
        nomeArquivo: String,
        modo: ModoImportacao,
        aoProgredir: (Int) -> Unit = {},
    ): PlanoImportacao

    /** Grava o [plano] em uma única transação (regra I4). @throws FalhaDeGravacaoException se falhar; nada muda. */
    suspend fun aplicar(plano: PlanoImportacao)

    /** A importação mais recente, se houver. */
    fun observarUltima(): Flow<ImportacaoRegistrada?>

    /**
     * Desfaz a importação [id] se for a última, no modo acrescentar e ainda não desfeita (FR-023a): exclui os
     * lançamentos dela (inclusive editados) e os cadastros que ela criou e que ficaram sem uso. As exclusões são
     * marcadas para sincronizar. Retorna `false` se não era possível desfazer.
     */
    suspend fun desfazer(id: Id): Boolean
}

/** Implementação sobre o Room. Grava em lotes, dentro de uma transação. */
class ImportacaoRepositoryImpl(
    private val db: ContaCertaDatabase,
    private val meta: MetadadosEscrita,
    private val novoId: () -> String = { UUID.randomUUID().toString() },
) : ImportacaoRepository {
    private val dao get() = db.importacaoDao()
    private val gravacao get() = db.gravacaoImportacaoDao()

    override suspend fun temLancamentos(): Boolean = dao.temLancamentos()

    override suspend fun analisar(
        arquivo: File,
        nomeArquivo: String,
        modo: ModoImportacao,
        aoProgredir: (Int) -> Unit,
    ): PlanoImportacao =
        withContext(Dispatchers.IO) {
            val leitura = LeitorPlanilha.abrir(arquivo, nomeArquivo).use { lerPlanilha(it, aoProgredir) }
            val atual =
                EstadoAtual(
                    contas = dao.contas().map { it.paraDominio() },
                    grupos = dao.grupos().map { it.paraDominio() },
                    categorias = dao.categorias().map { it.paraDominio() },
                    subcategorias = dao.subcategorias().map { it.paraDominio() },
                    chaves = if (modo == ModoImportacao.ACRESCENTAR) dao.chavesAtivas().toHashSet() else emptySet(),
                )
            leitura.montar(nomeArquivo, modo, atual, novoId(), novoId)
        }

    override suspend fun aplicar(plano: PlanoImportacao) =
        gravar {
            db.withTransaction {
                val agora = meta.agora()
                val aparelho = meta.deviceId()
                if (plano.modo == ModoImportacao.SUBSTITUIR) gravacao.excluirTodosLancamentos(agora, aparelho)
                gravarCadastros(plano, agora, aparelho)
                val nomesContas = dao.contas().associate { it.id to it.nome }
                plano.lancamentos.chunked(LOTE).forEach { lote ->
                    gravacao.inserirLancamentos(lote.map { entidade(it, nomesContas.getValue(it.contaId), agora, aparelho) })
                }
                dao.upsert(registro(plano, agora))
            }
        }

    private suspend fun gravarCadastros(
        plano: PlanoImportacao,
        agora: Long,
        aparelho: String,
    ) {
        gravacao.inserirGrupos(
            plano.novosGrupos.map {
                GrupoEntity(it.id, it.nome, it.nomeNorm, it.faixa.name, it.arquivado, it.ordem, agora, agora, null, aparelho)
            },
        )
        gravacao.inserirContas(
            plano.novasContas.map {
                ContaEntity(
                    it.id,
                    it.nome,
                    it.nomeNorm,
                    it.tipo.name,
                    it.saldoInicial.cents,
                    it.cor,
                    it.icone,
                    it.arquivada,
                    it.ordem,
                    agora,
                    agora,
                    null,
                    aparelho,
                )
            },
        )
        gravacao.inserirCategorias(
            plano.novasCategorias.map {
                CategoriaEntity(
                    it.id,
                    it.nome,
                    it.nomeNorm,
                    it.tipo.name,
                    it.grupoPadraoId,
                    it.arquivada,
                    it.ordem,
                    agora,
                    agora,
                    null,
                    aparelho,
                )
            },
        )
        gravacao.inserirSubcategorias(
            plano.novasSubcategorias.map {
                SubcategoriaEntity(it.id, it.categoriaId, it.nome, it.nomeNorm, it.arquivada, agora, agora, null, aparelho)
            },
        )
    }

    private fun registro(
        plano: PlanoImportacao,
        agora: Long,
    ): ImportacaoEntity {
        val r = plano.resumo
        return ImportacaoEntity(
            id = plano.importacaoId,
            nomeArquivo = plano.nomeArquivo,
            iniciadaEm = agora,
            modo = plano.modo.name,
            abasLidas = r.abasLidas,
            abasIgnoradas = r.abasIgnoradas,
            importados = r.importados,
            duplicados = r.duplicados,
            semData = r.semData,
            semValor = r.semValor,
            contasCriadas = plano.novasContas.map { it.id },
            categoriasCriadas = plano.novasCategorias.map { it.id },
            subcategoriasCriadas = plano.novasSubcategorias.map { it.id },
            gruposCriados = plano.novosGrupos.map { it.id },
        )
    }

    override fun observarUltima(): Flow<ImportacaoRegistrada?> = dao.observarUltima().map { it?.paraDominio() }

    override suspend fun desfazer(id: Id): Boolean =
        gravar {
            db.withTransaction {
                val ultima = dao.ultima()?.takeIf { it.id == id && it.paraDominio().podeDesfazer } ?: return@withTransaction false
                val agora = meta.agora()
                val aparelho = meta.deviceId()
                gravacao.excluirLancamentosDaImportacao(id, agora, aparelho)
                gravacao.excluirSubcategoriasSemUso(ultima.subcategoriasCriadas, agora, aparelho)
                gravacao.excluirCategoriasSemUso(ultima.categoriasCriadas, agora, aparelho)
                gravacao.excluirGruposSemUso(ultima.gruposCriados, agora, aparelho)
                gravacao.excluirContasSemUso(ultima.contasCriadas, agora, aparelho)
                dao.upsert(ultima.copy(desfeita = true))
                true
            }
        }

    private fun entidade(
        l: Lancamento,
        nomeConta: String,
        agora: Long,
        aparelho: String,
    ) = LancamentoEntity(
        id = l.id,
        data = l.data.toEpochDays().toInt(),
        tipo = l.tipo.name,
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
        ehTransferencia = l.ehTransferencia,
        dedupeKey = DedupeKey.gerar(l.data, nomeConta, l.descricao, l.entrada, l.saida, l.transfEntrada, l.transfSaida),
        createdAt = agora,
        updatedAt = agora,
        deviceId = aparelho,
    )

    private suspend fun <T> gravar(bloco: suspend () -> T): T =
        try {
            bloco()
        } catch (e: SQLiteException) {
            throw FalhaDeGravacaoException(e)
        }

    private companion object {
        const val LOTE = 500
    }
}

private fun ImportacaoEntity.paraDominio() =
    ImportacaoRegistrada(id, nomeArquivo, iniciadaEm, ModoImportacao.valueOf(modo), importados, desfeita)
