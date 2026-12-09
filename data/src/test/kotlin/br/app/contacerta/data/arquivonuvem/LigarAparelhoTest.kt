package br.app.contacerta.data.arquivonuvem

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.repo.LancamentoRepositoryImpl
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Spec 002, fatia "Já tenho um arquivo": US2-1 a US2-3, FR-010, FR-011, FR-013 e FR-014, com dois bancos. */
@RunWith(RobolectricTestRunner::class)
class LigarAparelhoTest {
    private val arquivo = ArquivoFalso()
    private val a = Aparelho("aparelho-a", 1_000)
    private val b = Aparelho("aparelho-b", 500_000)

    /** Um aparelho simulado: banco, relógio e vínculo próprios, mesmo arquivo. */
    private inner class Aparelho(
        nome: String,
        inicio: Long,
    ) {
        val meta = MetadadosFake(inicio, nome)
        val db: ContaCertaDatabase = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
        val cadastros = CadastroRepositoryImpl(db, meta)
        val lancamentos = LancamentoRepositoryImpl(db, meta)
        val vinculos = VinculoEmMemoria()
        val writer = BackupWriter(db, "teste")
        val sync = SincronizacaoArquivo(db, meta, writer, RestaurarBackup(db, meta), arquivo, vinculos, { 9_000 }, 1_000)

        suspend fun criar() = assertIs<ResultadoArquivo.Ok>(sync.criar(URI, SENHA))

        suspend fun ligar(senha: String = SENHA) = sync.ligar(URI, senha)

        suspend fun contas() = cadastros.observarContas().first()

        suspend fun descricoes() = lancamentos.observarTodos().first().map { it.descricao }.toSet()

        suspend fun saida(
            id: String,
            descricao: String,
        ) = lancamentos.salvar(
            Lancamento(
                id,
                LocalDate(2026, 3, 10),
                TipoLancamento.SAIDA,
                contas().first { it.nome == "Nubank" }.id,
                null,
                descricao,
                cadastros.observarCategorias().first().first { it.nome == "Alimentação" }.id,
                null,
                cadastros.observarGrupos().first().first { it.nome == "Necessidades" }.id,
                saida = Money(1_000),
            ),
        )
    }

    @After
    fun tearDown() {
        a.db.close()
        b.db.close()
    }

    @Test
    fun `aparelho vazio recebe tudo e fica ligado`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.saida("l1", "Mercado")
            a.criar()
            val v = assertIs<ResultadoArquivo.Ok>(b.ligar()).vinculo
            assertEquals(v, b.vinculos.obter())
            assertEquals(9_000, v.ultimaGravacao)
            assertEquals(setOf("Mercado"), b.descricoes())
            assertEquals(a.contas().map { it.id }.toSet(), b.contas().map { it.id }.toSet())
        }

    @Test
    fun `aparelho com dados junta os dois lados sem duplicar cadastros`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.saida("l1", "Mercado")
            a.criar()
            b.cadastros.carregarListaSugerida()
            b.saida("l2", "Padaria")
            assertIs<ResultadoArquivo.Ok>(b.ligar())
            assertIs<ResultadoArquivo.Ok>(a.sync.atualizar())
            listOf(a, b).forEach { aparelho ->
                assertEquals(setOf("Mercado", "Padaria"), aparelho.descricoes())
                assertEquals(10, aparelho.contas().size)
                val ids = aparelho.contas().map { it.id }
                assertTrue(aparelho.lancamentos.observarTodos().first().all { it.contaId in ids })
            }
        }

    @Test
    fun `ligar de novo ao mesmo arquivo nao muda nada`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.saida("l1", "Mercado")
            a.criar()
            a.sync.desligar()
            assertIs<ResultadoArquivo.Ok>(a.ligar())
            assertEquals(setOf("Mercado"), a.descricoes())
            assertEquals(10, a.contas().size)
        }

    @Test
    fun `atualizar preserva o que o outro aparelho gravou, e a edicao mais nova vence`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.saida("l1", "Mercado")
            a.criar()
            b.ligar()
            b.saida("l1", "Mercado editado")
            b.saida("l2", "Padaria")
            b.sync.atualizar()
            a.saida("l3", "Farmácia")
            a.sync.atualizar()
            b.sync.atualizar()
            val esperado = setOf("Mercado editado", "Padaria", "Farmácia")
            assertEquals(esperado, a.descricoes())
            assertEquals(esperado, b.descricoes())
        }

    @Test
    fun `exclusao feita em um aparelho nao volta pelo outro`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.saida("l1", "Mercado")
            a.criar()
            b.ligar()
            b.lancamentos.excluir("l1")
            b.sync.atualizar()
            a.sync.atualizar()
            b.sync.atualizar()
            assertTrue(a.descricoes().isEmpty())
            assertTrue(b.descricoes().isEmpty())
        }

    @Test
    fun `senha errada, arquivo estranho ou backup comum nao mudam nada`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.criar()
            val original = arquivo.conteudo
            assertEquals(ResultadoArquivo.SenhaIncorreta, b.ligar("outra-senha"))
            assertContentEquals(original, arquivo.conteudo)

            val backupComum = ByteArrayOutputStream().also { a.writer.gerar(it, SENHA.toCharArray()) }.toByteArray()
            listOf(ByteArray(0), "foto".encodeToByteArray(), original.copyOf(original.size / 2), backupComum).forEach { outro ->
                arquivo.conteudo = outro
                assertEquals(ResultadoArquivo.NaoReconhecido, b.ligar())
                assertContentEquals(outro, arquivo.conteudo)
            }
            assertTrue(b.contas().isEmpty())
            assertNull(b.vinculos.obter())
        }

    @Test
    fun `atualizar nao sobrescreve um arquivo que nao consegue ler`() =
        runTest {
            a.criar()
            arquivo.conteudo = "estragado".encodeToByteArray()
            assertEquals(ResultadoArquivo.NaoReconhecido, a.sync.atualizar())
            assertEquals("estragado", arquivo.conteudo.decodeToString())
            assertNotNull(a.vinculos.obter())
        }

    @Test
    fun `sem conseguir gravar de volta, os dados ja recebidos ficam e o aparelho continua ligado`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.criar()
            b.cadastros.salvarCategoria(Categoria("pets", "Pets", TipoCategoria.DESPESA))
            arquivo.falhaAoGravar = true
            assertIs<ResultadoArquivo.GravacaoPendente>(b.ligar())
            assertEquals(10, b.contas().size)
            assertEquals(0, b.vinculos.obter()?.ultimaGravacao)
            arquivo.falhaAoGravar = false
            assertIs<ResultadoArquivo.Ok>(b.sync.atualizar())
        }

    @Test
    fun `senha trocada em um aparelho e pedida no outro, sem perder o que ele tinha`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.criar()
            b.ligar()
            assertIs<ResultadoArquivo.Ok>(a.sync.trocarSenha("senha-nova"))
            b.saida("l1", "Padaria")
            assertEquals(ResultadoArquivo.SenhaIncorreta, b.sync.atualizar())
            assertEquals(ErroVinculo.SENHA, b.vinculos.obter()?.erro)
            assertIs<ResultadoArquivo.Ok>(b.ligar("senha-nova"))
            assertIs<ResultadoArquivo.Ok>(a.sync.atualizar())
            assertEquals(setOf("Padaria"), a.descricoes())
        }

    @Test
    fun `servico que nao mantem o acesso e recusado antes de juntar`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.criar()
            arquivo.mantemAcesso = false
            assertEquals(ResultadoArquivo.AcessoNaoMantido, b.ligar())
            assertTrue(b.contas().isEmpty())
        }

    private companion object {
        const val URI = "content://drive/1"
        const val SENHA = "senha-forte"
    }
}
