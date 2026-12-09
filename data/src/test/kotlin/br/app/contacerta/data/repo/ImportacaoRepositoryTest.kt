package br.app.contacerta.data.repo

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.files.ArquivoIlegivelException
import br.app.contacerta.data.files.Planilhas
import br.app.contacerta.data.files.XlsxWriter
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.system.measureTimeMillis
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** T091 — importação atômica (I4), duplicados no banco (I3), substituir, desfazer (FR-023a) e desempenho. */
@RunWith(RobolectricTestRunner::class)
class ImportacaoRepositoryTest {
    @get:Rule
    val pasta = TemporaryFolder()

    private lateinit var db: ContaCertaDatabase
    private lateinit var repo: ImportacaoRepositoryImpl
    private lateinit var lancamentos: LancamentoRepositoryImpl
    private lateinit var cadastros: CadastroRepositoryImpl
    private val planilha = Planilhas.fixture("importacao-excel.xlsx")

    @Before
    fun setUp() =
        runTest {
            db = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
            val meta = MetadadosFake()
            repo = ImportacaoRepositoryImpl(db, meta)
            lancamentos = LancamentoRepositoryImpl(db, meta)
            cadastros = CadastroRepositoryImpl(db, meta)
            cadastros.salvarConta(Conta("nubank", "Nubank", TipoConta.CORRENTE, cor = 0, icone = "banco"))
            cadastros.salvarGrupo(Grupo("nec", "Necessidades", FaixaRegra.NECESSIDADES))
            cadastros.salvarCategoria(Categoria("ali", "Alimentação", TipoCategoria.DESPESA))
        }

    @After
    fun tearDown() = db.close()

    private suspend fun ativos() = lancamentos.observarTodos().first()

    private suspend fun importar(modo: ModoImportacao = ModoImportacao.ACRESCENTAR) =
        repo.analisar(planilha, "planilha.xlsx", modo).also { repo.aplicar(it) }

    @Test
    fun `importa reaproveitando cadastros e registra a importacao`() =
        runTest {
            assertFalse(repo.temLancamentos())
            val plano = importar()
            assertEquals(12, plano.resumo.importados)
            assertTrue("Nubank" !in plano.resumo.contasCriadas)
            assertTrue("Banco do Brasil" in plano.resumo.contasCriadas)
            assertEquals(12, ativos().size)
            assertTrue(repo.temLancamentos())
            val nubank = ativos().filter { it.contaId == "nubank" }
            assertTrue(nubank.isNotEmpty())
            val ultima = repo.observarUltima().first()!!
            assertEquals("planilha.xlsx", ultima.nomeArquivo)
            assertEquals(12, ultima.importados)
            assertTrue(ultima.podeDesfazer)
            assertTrue(ativos().single { it.descricao == "Transferência para Nubank" }.ehTransferencia)
        }

    @Test
    fun `reimportar acrescentando nao duplica`() =
        runTest {
            importar()
            val segunda = repo.analisar(planilha, "planilha.xlsx", ModoImportacao.ACRESCENTAR)
            assertEquals(0, segunda.resumo.importados)
            assertEquals(13, segunda.resumo.duplicados)
            assertTrue(segunda.novasContas.isEmpty())
        }

    @Test
    fun `lancamento criado no app conta como duplicado`() =
        runTest {
            lancamentos.salvar(
                Lancamento(
                    "manual",
                    LocalDate(2026, 2, 1),
                    TipoLancamento.SAIDA,
                    "nubank",
                    null,
                    "cinema",
                    "ali",
                    null,
                    "nec",
                    saida = Money(5_000),
                ),
            )
            val plano = repo.analisar(planilha, "planilha.xlsx", ModoImportacao.ACRESCENTAR)
            assertEquals(2, plano.resumo.duplicados)
            assertEquals(11, plano.resumo.importados)
        }

    @Test
    fun `substituir exclui os lancamentos atuais e nao pode ser desfeita`() =
        runTest {
            importar()
            val plano = importar(ModoImportacao.SUBSTITUIR)
            assertEquals(13, plano.resumo.importados)
            assertEquals(13, ativos().size)
            val ultima = repo.observarUltima().first()!!
            assertFalse(ultima.podeDesfazer)
            assertFalse(repo.desfazer(ultima.id))
            assertEquals(13, ativos().size)
        }

    @Test
    fun `falha no meio nao altera nada`() =
        runTest {
            val plano = repo.analisar(planilha, "planilha.xlsx", ModoImportacao.ACRESCENTAR)
            // Lançamento apontando para uma conta inexistente: a gravação falha depois de criar os cadastros.
            val defeituoso = plano.copy(lancamentos = plano.lancamentos + plano.lancamentos.first().copy(id = "x", contaId = "inexistente"))
            assertFailsWith<NoSuchElementException> { repo.aplicar(defeituoso) }
            assertTrue(ativos().isEmpty())
            assertEquals(listOf("Nubank"), cadastros.observarContas().first().map { it.nome })
            assertNull(repo.observarUltima().first())
        }

    @Test
    fun `arquivo ilegivel nao altera nada`() =
        runTest {
            assertFailsWith<ArquivoIlegivelException> {
                repo.analisar(Planilhas.fixture("importacao-corrompido.xlsx"), "x.xlsx", ModoImportacao.ACRESCENTAR)
            }
            assertTrue(ativos().isEmpty())
        }

    @Test
    fun `desfazer remove lancamentos editados e cadastros sem uso`() =
        runTest {
            val plano = importar()
            val editado = ativos().first { it.descricao == "Farmácia" }
            lancamentos.salvar(editado.copy(descricao = "Farmácia (editado)"))
            val bancoDoBrasil = plano.novasContas.single { it.nome == "Banco do Brasil" }
            val itau = plano.novasContas.single { it.nome == "Itaú" }
            // Depois da importação, o usuário lança algo no Itaú: a conta continua em uso.
            lancamentos.salvar(
                Lancamento(
                    "depois",
                    LocalDate(2026, 3, 1),
                    TipoLancamento.SAIDA,
                    itau.id,
                    null,
                    "Taxa",
                    "ali",
                    null,
                    "nec",
                    saida = Money(100),
                ),
            )

            assertTrue(repo.desfazer(plano.importacaoId))
            assertEquals(listOf("depois"), ativos().map { it.id })
            val contas = cadastros.observarContas().first().map { it.nome }
            assertTrue("Nubank" in contas, "conta que já existia fica")
            assertTrue("Itaú" in contas, "conta em uso fica")
            assertTrue(bancoDoBrasil.nome !in contas, "conta criada e sem uso sai")
            val categorias = cadastros.observarCategorias().first().map { it.nome }
            assertEquals(listOf("Alimentação"), categorias)
            assertFalse(repo.observarUltima().first()!!.podeDesfazer)
            assertFalse(repo.desfazer(plano.importacaoId), "não desfaz duas vezes")
            // As exclusões ficam marcadas para sincronizar.
            assertTrue(db.lancamentoDao().obter(editado.id)!!.let { it.deletedAt != null && it.dirty })
        }

    @Test
    fun `so a ultima importacao pode ser desfeita`() =
        runTest {
            val primeira = importar()
            val arquivo = pasta.newFile("outra.xlsx")
            arquivo.outputStream().use { XlsxWriter.escrever(it, Planilhas.linhasGeradas(3)) }
            repo.aplicar(repo.analisar(arquivo, "outra.xlsx", ModoImportacao.ACRESCENTAR))
            assertFalse(repo.desfazer(primeira.importacaoId))
        }

    @Test
    fun `10 mil linhas em menos de 30 segundos`() =
        runTest(timeout = 2.minutes) {
            val arquivo = pasta.newFile("dez-mil.xlsx")
            arquivo.outputStream().use { XlsxWriter.escrever(it, Planilhas.linhasGeradas(10_000)) }
            var linhasLidas = 0
            val ms =
                measureTimeMillis {
                    val plano = repo.analisar(arquivo, "dez-mil.xlsx", ModoImportacao.ACRESCENTAR) { linhasLidas = it }
                    repo.aplicar(plano)
                }
            assertEquals(10_000, linhasLidas)
            assertEquals(10_000, ativos().size)
            assertTrue(ms < 30_000, "levou $ms ms")
            // A lista filtrada da US3 enxerga tudo o que foi importado.
            assertEquals(
                10_000,
                ConsultaLancamentosRepositoryImpl(db).listar(FiltroLancamentos.VAZIO, Periodo.TODOS, Ordenacao.PADRAO).size,
            )
        }
}
