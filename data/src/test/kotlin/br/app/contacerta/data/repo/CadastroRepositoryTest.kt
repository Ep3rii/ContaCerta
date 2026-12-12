package br.app.contacerta.data.repo

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.repo.CadastroEmUsoException
import br.app.contacerta.domain.repo.NomeDuplicadoException
import br.app.contacerta.domain.repo.TipoCadastro
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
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
    fun `lista sugerida com bancos escolhidos grava so essas contas e todas as categorias (spec 016)`() =
        runTest {
            repo.carregarListaSugerida(setOf("Itaú", "PicPay"))
            assertEquals(listOf("Itaú", "PicPay"), repo.observarContas().first().map { it.nome })
            assertEquals(12, repo.observarCategorias().first().size)
        }

    @Test
    fun `lista sugerida grava 10 contas, 5 grupos e 12 categorias e e idempotente`() =
        runTest {
            repo.carregarListaSugerida()
            repo.carregarListaSugerida()
            assertEquals(10, repo.observarContas().first().size)
            assertEquals(5, repo.observarGrupos().first().size)
            val categorias = repo.observarCategorias().first()
            assertEquals(12, categorias.size)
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

    private suspend fun cenario(): LancamentoRepositoryImpl {
        repo.salvarConta(Conta("itau", "Itaú", TipoConta.CORRENTE, cor = 0, icone = "banco"))
        repo.salvarConta(Conta("nu", "Nubank", TipoConta.CORRENTE, cor = 0, icone = "banco"))
        repo.salvarConta(Conta("cart", "Carteira", TipoConta.CARTEIRA, cor = 0, icone = "carteira"))
        repo.salvarGrupo(Grupo("nec", "Necessidades", FaixaRegra.NECESSIDADES))
        repo.salvarGrupo(Grupo("des", "Desejos", FaixaRegra.DESEJOS))
        repo.salvarCategoria(Categoria("ali", "Alimentação", TipoCategoria.DESPESA, grupoPadraoId = "nec"))
        repo.salvarCategoria(Categoria("out", "Outros", TipoCategoria.AMBOS, grupoPadraoId = "des"))
        repo.salvarCategoria(Categoria("ts", "TRANSF SAIDA", TipoCategoria.TRANSFERENCIA))
        repo.salvarSubcategoria(Subcategoria("mer", "ali", "Mercado"))
        repo.salvarSubcategoria(Subcategoria("pad", "ali", "Padaria"))
        val lancamentos = LancamentoRepositoryImpl(db, MetadadosFake())
        val d = LocalDate(2026, 3, 10)
        lancamentos.salvar(Lancamento("l1", d, TipoLancamento.SAIDA, "itau", null, "Mercado", "ali", "mer", "nec", saida = Money(100)))
        lancamentos.salvar(Lancamento("l2", d, TipoLancamento.SAIDA, "nu", "itau", "Ajuste", "out", null, "nec", saida = Money(200)))
        lancamentos.salvar(Lancamento("l3", d, TipoLancamento.SAIDA, "cart", null, "Pão", "ali", "pad", "des", saida = Money(300)))
        return lancamentos
    }

    @Test
    fun `excluir conta em uso exige destino e move os lancamentos`() =
        runTest {
            val lancamentos = cenario()
            assertEquals(2, repo.contarUsos(TipoCadastro.CONTA, "itau"))
            val erro = assertFailsWith<CadastroEmUsoException> { repo.excluir(TipoCadastro.CONTA, "itau", null) }
            assertEquals(2, erro.quantidade)
            repo.excluir(TipoCadastro.CONTA, "itau", "cart")
            assertEquals("cart", lancamentos.obter("l1")!!.contaId)
            assertEquals("cart", lancamentos.obter("l2")!!.contaVinculadaId)
            assertTrue(repo.observarContas().first().none { it.id == "itau" })
            val conta = db.contaDao().obter("itau")!!
            assertTrue(conta.deletedAt != null && conta.dirty)
            assertTrue(db.lancamentoDao().obter("l1")!!.dirty)
            assertFailsWith<IllegalArgumentException> { repo.excluir(TipoCadastro.CONTA, "nu", "nu") }
        }

    @Test
    fun `excluir conta sem uso nao pede destino e arquivar mantem o historico`() =
        runTest {
            cenario()
            repo.salvarConta(Conta("vazia", "Vazia", TipoConta.POUPANCA, cor = 0, icone = "poupanca"))
            assertEquals(0, repo.contarUsos(TipoCadastro.CONTA, "vazia"))
            repo.excluir(TipoCadastro.CONTA, "vazia", null)
            assertTrue(repo.observarContas().first().none { it.id == "vazia" })
            val nubank = repo.observarContas().first().single { it.id == "nu" }
            repo.salvarConta(nubank.copy(arquivada = true))
            assertTrue(repo.observarContas().first().single { it.id == "nu" }.arquivada)
            assertEquals(1, repo.contarUsos(TipoCadastro.CONTA, "nu"))
        }

    @Test
    fun `excluir categoria move para o destino, limpa a subcategoria e recalcula transferencia`() =
        runTest {
            val lancamentos = cenario()
            repo.excluir(TipoCadastro.CATEGORIA, "ali", "ts")
            val l1 = lancamentos.obter("l1")!!
            assertEquals("ts", l1.categoriaId)
            assertEquals(null, l1.subcategoriaId)
            assertTrue(l1.ehTransferencia)
            assertEquals(TipoLancamento.TRANSFERENCIA, l1.tipo)
            assertTrue(repo.observarSubcategorias().first().none { it.categoriaId == "ali" })
            assertTrue(repo.observarCategorias().first().none { it.id == "ali" })
        }

    @Test
    fun `excluir subcategoria sem destino deixa os lancamentos sem subcategoria`() =
        runTest {
            val lancamentos = cenario()
            repo.excluir(TipoCadastro.SUBCATEGORIA, "mer", null)
            assertEquals(null, lancamentos.obter("l1")!!.subcategoriaId)
            repo.excluir(TipoCadastro.SUBCATEGORIA, "pad", null)
            assertTrue(repo.observarSubcategorias().first().isEmpty())
            // O destino de uma subcategoria precisa ser da mesma categoria do lançamento.
            repo.salvarSubcategoria(Subcategoria("feira", "ali", "Feira"))
            repo.salvarSubcategoria(Subcategoria("diversos", "out", "Diversos"))
            lancamentos.salvar(lancamentos.obter("l1")!!.copy(subcategoriaId = "feira"))
            assertFailsWith<IllegalArgumentException> { repo.excluir(TipoCadastro.SUBCATEGORIA, "feira", "diversos") }
            assertEquals("feira", lancamentos.obter("l1")!!.subcategoriaId, "nada muda quando o destino é recusado")
        }

    @Test
    fun `excluir grupo move lancamentos e troca o grupo padrao das categorias`() =
        runTest {
            val lancamentos = cenario()
            assertFailsWith<CadastroEmUsoException> { repo.excluir(TipoCadastro.GRUPO, "des", null) }
            repo.excluir(TipoCadastro.GRUPO, "des", "nec")
            assertEquals("nec", lancamentos.obter("l3")!!.grupoId)
            assertEquals("nec", repo.observarCategorias().first().single { it.id == "out" }.grupoPadraoId)
            assertTrue(repo.observarGrupos().first().none { it.id == "des" })
        }

    @Test
    fun `mudar o tipo da categoria recalcula os lancamentos e renomear preserva o vinculo`() =
        runTest {
            val lancamentos = cenario()
            val outros = repo.observarCategorias().first().single { it.id == "out" }
            repo.salvarCategoria(outros.copy(tipo = TipoCategoria.TRANSFERENCIA))
            assertTrue(lancamentos.obter("l2")!!.ehTransferencia)
            repo.salvarCategoria(outros.copy(nome = "Diversos", tipo = TipoCategoria.AMBOS))
            val l2 = lancamentos.obter("l2")!!
            assertTrue(!l2.ehTransferencia)
            assertEquals(TipoLancamento.SAIDA, l2.tipo)
            assertEquals("out", l2.categoriaId)
            assertEquals("Diversos", repo.observarCategorias().first().single { it.id == "out" }.nome)
        }

    @Test
    fun `reordenar contas grava a ordem manual`() =
        runTest {
            cenario()
            repo.reordenarContas(listOf("cart", "nu", "itau"))
            assertEquals(listOf("cart", "nu", "itau"), repo.observarContas().first().map { it.id })
        }
}
