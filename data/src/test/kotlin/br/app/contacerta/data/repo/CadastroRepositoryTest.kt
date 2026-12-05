package br.app.contacerta.data.repo

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.repo.NomeDuplicadoException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class CadastroRepositoryTest {
    private lateinit var db: ContaCertaDatabase
    private lateinit var repo: CadastroRepositoryImpl

    @Before
    fun setUp() {
        db = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
        repo = CadastroRepositoryImpl(db, MetadadosFake())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `lista sugerida grava 10 contas, 9 grupos e 22 categorias e e idempotente`() =
        runTest {
            repo.carregarListaSugerida()
            repo.carregarListaSugerida()
            assertEquals(10, repo.observarContas().first().size)
            assertEquals(9, repo.observarGrupos().first().size)
            val categorias = repo.observarCategorias().first()
            assertEquals(22, categorias.size)
            val grupos = repo.observarGrupos().first().map { it.id }.toSet()
            assertTrue(categorias.all { it.grupoPadraoId == null || it.grupoPadraoId in grupos })
        }

    @Test
    fun `nome duplicado ignorando acentos e maiusculas e recusado`() =
        runTest {
            repo.salvarConta(Conta("c1", "Itaú", TipoConta.CORRENTE, cor = 0, icone = "banco"))
            assertFailsWith<NomeDuplicadoException> {
                repo.salvarConta(Conta("c2", " ITAU ", TipoConta.CORRENTE, cor = 0, icone = "banco"))
            }
        }

    @Test
    fun `renomear a propria conta e marcar como pendente`() =
        runTest {
            repo.salvarConta(Conta("c1", "Carteira", TipoConta.CARTEIRA, cor = 0, icone = "carteira"))
            repo.salvarConta(Conta("c1", "Carteira física", TipoConta.CARTEIRA, cor = 0, icone = "carteira"))
            val entidade = db.contaDao().obter("c1")!!
            assertEquals("Carteira física", entidade.nome)
            assertEquals("carteira fisica", entidade.nomeNorm)
            assertTrue(entidade.dirty)
            assertTrue(entidade.updatedAt > entidade.createdAt)
        }

    @Test
    fun `subcategoria e unica por categoria`() =
        runTest {
            repo.salvarSubcategoria(Subcategoria("s1", "cat1", "Mercado"))
            repo.salvarSubcategoria(Subcategoria("s2", "cat2", "Mercado"))
            assertFailsWith<NomeDuplicadoException> { repo.salvarSubcategoria(Subcategoria("s3", "cat1", "mercado")) }
        }

    @Test
    fun `nome vazio ou longo demais e recusado`() =
        runTest {
            assertFailsWith<IllegalArgumentException> {
                repo.salvarConta(Conta("c1", "  ", TipoConta.CORRENTE, cor = 0, icone = "banco"))
            }
            assertFailsWith<IllegalArgumentException> {
                repo.salvarConta(Conta("c1", "x".repeat(61), TipoConta.CORRENTE, cor = 0, icone = "banco"))
            }
        }
}
