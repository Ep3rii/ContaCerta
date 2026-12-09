package br.app.contacerta.data.arquivonuvem

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.ModoRestauracao
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.repo.LancamentoRepositoryImpl
import br.app.contacerta.data.repo.LancamentosExcluidos
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.repo.TipoCadastro
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Casos em que dados sumiam ou voltavam ao sincronizar dois aparelhos. */
@RunWith(RobolectricTestRunner::class)
class PerdaDeDadosTest {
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

    private suspend fun ligarOsDois() {
        a.cadastros.carregarListaSugerida()
        a.saida("l1", "Mercado")
        a.criar()
        b.ligar()
    }

    private suspend fun restaurarDepoisDeExcluir(modo: ModoRestauracao) {
        ligarOsDois()
        val backup = ByteArrayOutputStream().also { a.writer.gerar(it, null) }.toByteArray()
        a.lancamentos.excluir("l1")
        a.sync.atualizar()
        b.sync.atualizar()
        val r = RestaurarBackup(a.db, a.meta)
        r.aplicar(r.ler(backup.inputStream(), null).conteudo, modo)
        assertEquals(setOf("Mercado"), a.descricoes(), "logo depois de restaurar")
        listOf(a, b, a).forEach { it.sync.atualizar() }
        assertEquals(setOf("Mercado"), a.descricoes(), "depois de sincronizar")
        assertEquals(setOf("Mercado"), b.descricoes())
    }

    @Test
    fun `backup restaurado substituindo continua depois de sincronizar`() = runTest { restaurarDepoisDeExcluir(ModoRestauracao.SUBSTITUIR) }

    @Test
    fun `backup restaurado mesclando continua depois de sincronizar`() = runTest { restaurarDepoisDeExcluir(ModoRestauracao.MESCLAR) }

    @Test
    fun `edicao feita por ultimo num aparelho com o relogio atrasado nao volta atras`() =
        runTest {
            b.cadastros.carregarListaSugerida()
            b.saida("l1", "Mercado")
            b.criar()
            a.ligar()
            a.saida("l1", "Mercado corrigido")
            listOf(a, b, a).forEach { it.sync.atualizar() }
            assertEquals(setOf("Mercado corrigido"), a.descricoes())
        }

    @Test
    fun `saldo inicial definido no segundo aparelho nao se perde ao ligar`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.criar()
            b.cadastros.carregarListaSugerida()
            b.cadastros.salvarConta(b.contas().first { it.nome == "Nubank" }.copy(saldoInicial = Money(50_000)))
            b.ligar()
            assertEquals(Money(50_000), b.contas().first { it.nome == "Nubank" }.saldoInicial)
        }

    private suspend fun apagarTudoEmB() {
        ligarOsDois()
        (2..10).forEach { a.saida("l$it", "Gasto $it") }
        a.sync.atualizar()
        b.sync.atualizar()
        (1..10).forEach { b.lancamentos.excluir("l$it") }
        assertIs<ResultadoArquivo.Ok>(b.sync.atualizar())
    }

    @Test
    fun `arquivo que apagaria quase tudo espera a decisao, e manter vence nos dois aparelhos`() =
        runTest {
            apagarTudoEmB()
            assertEquals(ResultadoArquivo.ExclusaoEmMassa(10), a.sync.atualizar())
            assertEquals(10, a.descricoes().size, "nada foi apagado")
            assertEquals(ErroVinculo.EXCLUSAO_EM_MASSA to 10, a.vinculos.obter()?.let { it.erro to it.exclusoes })
            b.saida("novo", "Entrada nova")
            assertIs<ResultadoArquivo.Ok>(a.sync.atualizar(DecisaoExclusao.MANTER))
            listOf(b, a).forEach { assertIs<ResultadoArquivo.Ok>(it.sync.atualizar()) }
            listOf(a, b).forEach { assertEquals(11, it.descricoes().size) }
        }

    @Test
    fun `lancamentos apagados pela sincronizacao podem ser recuperados, com a conta que usavam`() =
        runTest {
            apagarTudoEmB()
            assertIs<ResultadoArquivo.Ok>(a.sync.atualizar(DecisaoExclusao.ACEITAR))
            a.cadastros.excluir(TipoCadastro.CONTA, a.contas().first { it.nome == "Nubank" }.id, null)
            assertTrue(a.descricoes().isEmpty())
            val excluidos = LancamentosExcluidos(a.db, a.meta)
            excluidos.listar().forEach { excluidos.recuperar(it.instante) }
            assertTrue(excluidos.listar().isEmpty())
            listOf(a, b).forEach { assertIs<ResultadoArquivo.Ok>(it.sync.atualizar()) }
            listOf(a, b).forEach { x ->
                assertEquals(10, x.descricoes().size)
                assertTrue(x.contas().any { it.nome == "Nubank" })
            }
        }

    @Test
    fun `ao ligar de novo, uma exclusao comum vale e uma exclusao em massa nao`() =
        runTest {
            ligarOsDois()
            (2..10).forEach { a.saida("l$it", "Gasto $it") }
            a.sync.atualizar()
            b.sync.atualizar()
            b.lancamentos.excluir("l1")
            b.sync.atualizar()
            assertIs<ResultadoArquivo.Ok>(a.ligar())
            assertEquals(9, a.descricoes().size)
            (2..10).forEach { b.lancamentos.excluir("l$it") }
            b.sync.atualizar()
            assertIs<ResultadoArquivo.Ok>(a.ligar())
            assertEquals(9, a.descricoes().size)
        }

    @Test
    fun `cadastros excluidos de mesmo nome voltam como um so`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            a.saida("l1", "Mercado")
            a.saida("l2", "Padaria")
            val conta = a.db.contaDao().obter(a.contas().first { it.nome == "Nubank" }.id)!!.copy(deletedAt = 5)
            a.db.contaDao().upsert(conta)
            a.db.contaDao().upsert(conta.copy(id = "outra"))
            a.db.lancamentoDao().upsert(a.db.lancamentoDao().obter("l2")!!.copy(contaId = "outra"))
            a.db.reparoDeReferenciasDao().reparar(a.meta.agora(), "aparelho-a")
            val nubank = a.contas().single { it.nome == "Nubank" }.id
            assertEquals(setOf(nubank), a.lancamentos.observarTodos().first().map { it.contaId }.toSet())
        }

    private companion object {
        const val URI = "content://drive/1"
        const val SENHA = "senha-forte"
    }
}
