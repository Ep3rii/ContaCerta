package br.app.contacerta.data.arquivonuvem

import androidx.test.core.app.ApplicationProvider
import br.app.contacerta.data.backup.BackupWriter
import br.app.contacerta.data.backup.RestaurarBackup
import br.app.contacerta.data.db.ContaCertaDatabase
import br.app.contacerta.data.db.DatabaseFactory
import br.app.contacerta.data.repo.CadastroRepositoryImpl
import br.app.contacerta.data.repo.LancamentoRepositoryImpl
import br.app.contacerta.data.testutil.MetadadosFake
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Spec 002, SC-002: 100 ciclos com dois aparelhos, edição sem rede, conflito e exclusão, e os dois terminam iguais. */
@RunWith(RobolectricTestRunner::class)
class ConvergenciaArquivoTest {
    private val arquivo = ArquivoFalso()
    private val a = Aparelho("aparelho-a", 1_000)
    private val b = Aparelho("aparelho-b", 1_000)

    private inner class Aparelho(
        nome: String,
        inicio: Long,
    ) {
        private val meta = MetadadosFake(inicio, nome)
        val db: ContaCertaDatabase = DatabaseFactory.emMemoria(ApplicationProvider.getApplicationContext())
        val cadastros = CadastroRepositoryImpl(db, meta)
        val lancamentos = LancamentoRepositoryImpl(db, meta)
        val sync =
            SincronizacaoArquivo(db, meta, BackupWriter(db, "teste"), RestaurarBackup(db, meta), arquivo, VinculoEmMemoria(), {
                9_000
            }, 1_000)

        suspend fun sincronizar() = assertIs<ResultadoArquivo.Ok>(sync.atualizar())

        suspend fun ativos(): List<Lancamento> = lancamentos.observarTodos().first().sortedBy { it.id }

        suspend fun novo(id: String) {
            val conta = cadastros.observarContas().first().first().id
            val categoria = cadastros.observarCategorias().first().first { it.nome == "Alimentação" }
            val grupo = requireNotNull(categoria.grupoPadraoId)
            val data = LocalDate(2026, 3, 10)
            lancamentos.salvar(Lancamento(id, data, TipoLancamento.SAIDA, conta, null, id, categoria.id, null, grupo, saida = Money(100)))
        }
    }

    @After
    fun tearDown() {
        a.db.close()
        b.db.close()
    }

    @Test
    fun `dois aparelhos terminam iguais, e nada excluido volta`() =
        runTest {
            a.cadastros.carregarListaSugerida()
            b.cadastros.carregarListaSugerida()
            a.sync.criar(URI, SENHA)
            assertIs<ResultadoArquivo.Ok>(b.sync.ligar(URI, SENHA))
            a.sincronizar()
            val sorteio = Random(SEMENTE)
            val excluidos = mutableSetOf<String>()
            repeat(CICLOS) { i -> alterar(i, if (sorteio.nextBoolean()) a else b, sorteio, excluidos) }
            listOf(a, b, a).forEach { it.sincronizar() }

            assertEquals(a.ativos(), b.ativos())
            assertTrue(a.ativos().isNotEmpty() && excluidos.isNotEmpty(), "o sorteio cobre criação e exclusão")
            assertTrue(a.ativos().none { it.id in excluidos }, "nenhum excluído voltou")
            assertEquals(a.cadastros.observarContas().first(), b.cadastros.observarContas().first())
            assertEquals(CONTAS_SUGERIDAS, a.cadastros.observarContas().first().size)
        }

    /** Uma alteração sorteada; em metade das vezes o aparelho fica "sem rede" e só sincroniza mais tarde. */
    private suspend fun alterar(
        ciclo: Int,
        aparelho: Aparelho,
        sorteio: Random,
        excluidos: MutableSet<String>,
    ) {
        val alvo = aparelho.ativos().randomOrNull(sorteio)
        when (sorteio.nextInt(OPERACOES)) {
            0 -> alvo?.let { l -> excluidos += aparelho.lancamentos.excluir(l.id).map { it.id } }
            1 -> alvo?.let { aparelho.lancamentos.salvar(it.copy(descricao = "Editado $ciclo")) }
            else -> aparelho.novo("l$ciclo")
        }
        if (sorteio.nextBoolean()) aparelho.sincronizar()
    }

    private companion object {
        const val URI = "content://drive/1"
        const val SENHA = "senha-forte"
        const val CICLOS = 100
        const val OPERACOES = 4
        const val SEMENTE = 7
        const val CONTAS_SUGERIDAS = 10
    }
}
