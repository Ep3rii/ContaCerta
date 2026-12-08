package br.app.contacerta.data.repo

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.sync.CodecSync
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.importacao.DedupeKey
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** T040 — gravação de lançamentos, transferências em par, exclusão e desfazer. */
@RunWith(RobolectricTestRunner::class)
class LancamentoRepositoryTest {
    private lateinit var db: ContaCertaDatabase
    private lateinit var repo: LancamentoRepositoryImpl
    private val data = LocalDate(2026, 3, 10)

    @Before
    fun setUp() =
        runTest {
            db = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
            val meta = MetadadosFake()
            repo = LancamentoRepositoryImpl(db, meta)
            val cadastros = CadastroRepositoryImpl(db, meta)
            cadastros.salvarConta(Conta("inter", "Inter", TipoConta.CORRENTE, cor = 0, icone = "banco"))
            cadastros.salvarConta(Conta("bb", "Banco do Brasil", TipoConta.CORRENTE, cor = 0, icone = "banco"))
            cadastros.salvarCategoria(Categoria("ali", "Alimentação", TipoCategoria.DESPESA))
            cadastros.salvarCategoria(Categoria("te", "TRANSF ENTRADA", TipoCategoria.TRANSFERENCIA))
            cadastros.salvarCategoria(Categoria("ts", "TRANSF SAIDA", TipoCategoria.TRANSFERENCIA))
        }

    @After
    fun tearDown() = db.close()

    private fun lanc(
        id: String,
        conta: String = "inter",
        categoria: String = "ali",
        saida: Long = 0,
        entrada: Long = 0,
        te: Long = 0,
        ts: Long = 0,
        transferenciaId: String? = null,
        vinculada: String? = null,
    ) = Lancamento(
        id = id,
        data = data,
        tipo = TipoLancamento.SAIDA,
        contaId = conta,
        contaVinculadaId = vinculada,
        descricao = "Supermercado Pão",
        categoriaId = categoria,
        grupoId = "g",
        entrada = Money(entrada),
        saida = Money(saida),
        transfEntrada = Money(te),
        transfSaida = Money(ts),
        transferenciaId = transferenciaId,
    )

    private fun par(valor: Long = 500_00) =
        lanc("s", conta = "inter", categoria = "ts", ts = valor, transferenciaId = "t1", vinculada = "bb") to
            lanc("e", conta = "bb", categoria = "te", te = valor, transferenciaId = "t1", vinculada = "inter")

    @Test
    fun `salvar materializa tipo, eh_transferencia, descricao_norm, dedupe_key e dirty`() =
        runTest {
            repo.salvar(lanc("l1", saida = 48_730))
            val e = db.lancamentoDao().obter("l1")!!
            assertEquals("SAIDA", e.tipo)
            assertFalse(e.ehTransferencia)
            assertEquals("supermercado pao", e.descricaoNorm)
            assertEquals(
                DedupeKey.gerar(data, "Inter", "Supermercado Pão", Money.ZERO, Money(48_730), Money.ZERO, Money.ZERO),
                e.dedupeKey,
            )
            assertTrue(e.dirty)
        }

    @Test
    fun `categoria de transferencia marca eh_transferencia mesmo sem valor nas colunas Transf`() =
        runTest {
            repo.salvar(lanc("l1", categoria = "te", entrada = 100_00))
            val e = db.lancamentoDao().obter("l1")!!
            assertTrue(e.ehTransferencia)
            assertEquals("TRANSFERENCIA", e.tipo)
        }

    @Test
    fun `transferencia grava os dois lados com o mesmo transferencia_id`() =
        runTest {
            val (s, e) = par()
            repo.salvarTransferencia(s, e)
            val lados = repo.obterTransferencia("t1")
            assertEquals(setOf("s", "e"), lados.map { it.id }.toSet())
            assertTrue(lados.all { it.ehTransferencia && it.tipo == TipoLancamento.TRANSFERENCIA })
        }

    @Test
    fun `excluir um lado exclui os dois e desfazer reativa enquanto nao enviado`() =
        runTest {
            val (s, e) = par()
            repo.salvarTransferencia(s, e)
            val excluidos = repo.excluir("e")
            assertEquals(2, excluidos.size)
            assertTrue(repo.observarTodos().first().isEmpty())
            assertTrue(db.lancamentoDao().obter("s")!!.deletedAt != null)

            repo.desfazerExclusao(excluidos)
            val ativos = repo.observarTodos().first()
            assertEquals(setOf("s", "e"), ativos.map { it.id }.toSet())
            assertNull(db.lancamentoDao().obter("s")!!.deletedAt)
        }

    @Test
    fun `desfazer depois que o tombstone subiu recria com novos ids`() =
        runTest {
            val (s, e) = par()
            repo.salvarTransferencia(s, e)
            val excluidos = repo.excluir("s")
            // simula o push do tombstone
            listOf("s", "e").forEach { id ->
                db.lancamentoDao().upsert(db.lancamentoDao().obter(id)!!.copy(dirty = false, serverRevision = 10))
            }
            repo.desfazerExclusao(excluidos)
            val ativos = repo.observarTodos().first()
            assertEquals(2, ativos.size)
            assertTrue(ativos.none { it.id == "s" || it.id == "e" })
            assertEquals(1, ativos.map { it.transferenciaId }.toSet().size)
            assertNotEquals("t1", ativos.first().transferenciaId)
            assertTrue(db.lancamentoDao().obter("s")!!.deletedAt != null)
        }

    @Test
    fun `substituir exclui e grava na mesma operacao`() =
        runTest {
            repo.salvar(lanc("old", saida = 100))
            val (s, e) = par()
            repo.substituir(listOf("old"), listOf(s, e))
            assertEquals(setOf("s", "e"), repo.observarTodos().first().map { it.id }.toSet())
            assertTrue(db.lancamentoDao().obter("old")!!.deletedAt != null)
            assertTrue(db.lancamentoDao().obter("old")!!.dirty)
        }

    @Test
    fun `editar atualiza updated_at e preserva created_at`() =
        runTest {
            repo.salvar(lanc("l1", saida = 100))
            val antes = db.lancamentoDao().obter("l1")!!
            repo.salvar(lanc("l1", saida = 200))
            val depois = db.lancamentoDao().obter("l1")!!
            assertEquals(antes.createdAt, depois.createdAt)
            assertTrue(depois.updatedAt > antes.updatedAt)
            assertEquals(200, depois.saida)
        }

    @Test
    fun `lista ativa vem mais recente primeiro`() =
        runTest {
            repo.salvar(lanc("a", saida = 1).copy(data = LocalDate(2026, 1, 1)))
            repo.salvar(lanc("b", saida = 1).copy(data = LocalDate(2026, 5, 1)))
            assertEquals(listOf("b", "a"), repo.observarTodos().first().map { it.id })
        }

    @Test
    fun `repeticao passa a marca para a copia e nao recria a que foi excluida (spec 003)`() =
        runTest {
            val origem = lanc("a", saida = 10_00).copy(repetirDia = 10)
            val copia = origem.copy(id = "b", data = LocalDate(2026, 4, 10))
            repo.salvar(origem)
            assertEquals(true, repo.avancarRepeticao(listOf("a"), listOf(copia)))
            assertEquals(listOf("b"), repo.obterRepetindo().map { it.id })
            assertEquals(null, repo.obter("a")!!.repetirDia)
            assertEquals(10, CodecSync.lancamento(CodecSync.json(db.lancamentoDao().obter("b")!!).comRevision()).repetirDia)
            repo.excluir("b")
            repo.salvar(origem)
            assertEquals(false, repo.avancarRepeticao(listOf("a"), listOf(copia)))
            assertEquals(null, repo.obter("b"))
            assertEquals(emptyList(), repo.obterRepetindo())
        }

    private fun JsonObject.comRevision() = JsonObject(this + ("revision" to JsonPrimitive(1)))
}
