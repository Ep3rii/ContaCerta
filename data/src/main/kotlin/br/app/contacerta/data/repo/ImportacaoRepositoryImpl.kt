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
import br.app.contacerta.data.escrita.MetadadosEscrita
import br.app.contacerta.data.files.LeitorPlanilha
import br.app.contacerta.data.files.lerPlanilha
import br.app.contacerta.domain.importacao.AbaInspecionada
import br.app.contacerta.domain.importacao.Correcoes
import br.app.contacerta.domain.importacao.DedupeKey
import br.app.contacerta.domain.importacao.EstadoAtual
import br.app.contacerta.domain.importacao.ImportacaoRegistrada
import br.app.contacerta.domain.importacao.InspecaoDeAba
import br.app.contacerta.domain.importacao.MapeamentoManual
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.importacao.PlanoImportacao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.novoIdAleatorio
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

/** Implementação sobre o Room. Grava em lotes, dentro de uma transação. */
class ImportacaoRepositoryImpl(
    private val db: ContaCertaDatabase,
    private val meta: MetadadosEscrita,
    private val novoId: () -> String = { novoIdAleatorio() },
) : ImportacaoRepository {
    private val dao get() = db.importacaoDao()
    private val gravacao get() = db.gravacaoImportacaoDao()

    override suspend fun temLancamentos(): Boolean = dao.temLancamentos()

    override suspend fun analisar(
        arquivo: File,
        nomeArquivo: String,
        modo: ModoImportacao,
        mapeamentos: Map<String, MapeamentoManual>,
        correcoes: Correcoes,
        aoProgredir: (Int) -> Unit,
    ): PlanoImportacao =
        withContext(Dispatchers.IO) {
            val leitura = LeitorPlanilha.abrir(arquivo, nomeArquivo).use { lerPlanilha(it, mapeamentos, aoProgredir) }
            val atual =
                EstadoAtual(
                    contas = dao.contas().map { it.paraDominio() },
                    grupos = dao.grupos().map { it.paraDominio() },
                    categorias = dao.categorias().map { it.paraDominio() },
                    subcategorias = dao.subcategorias().map { it.paraDominio() },
                    chaves = if (modo == ModoImportacao.ACRESCENTAR) dao.chavesAtivas().toHashSet() else emptySet(),
                )
            leitura.montar(nomeArquivo, modo, atual, novoId(), correcoes, novoId)
        }

    override suspend fun inspecionar(
        arquivo: File,
        nomeArquivo: String,
    ): List<AbaInspecionada> =
        withContext(Dispatchers.IO) {
            LeitorPlanilha.abrir(arquivo, nomeArquivo).use { planilha -> planilha.abas.mapNotNull(InspecaoDeAba::inspecionar) }
        }

    override suspend fun aplicar(plano: PlanoImportacao): Unit =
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
