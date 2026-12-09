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
import br.app.contacerta.domain.model.Subcategoria
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoLancamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Spec 002, F5: cadastros que passam a ter o mesmo nome em aparelhos diferentes (FR-011). */
@RunWith(RobolectricTestRunner::class)
class NomesRepetidosTest {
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
        val sync = SincronizacaoArquivo(db, meta, BackupWriter(db, "teste"), RestaurarBackup(db, meta), arquivo, vinculos, { 9_000 }, 1_000)

        suspend fun criar() = assertIs<ResultadoArquivo.Ok>(sync.criar(URI, SENHA))

        suspend fun ligar(senha: String = SENHA) = sync.ligar(URI, senha)

        suspend fun contas() = cadastros.observarContas().first()

        suspend fun conta(nome: String) = contas().single { it.nome == nome }

        suspend fun categoria(nome: String) = cadastros.observarCategorias().first().single { it.nome == nome }

        suspend fun subcategorias(categoria: String) =
            categoria(categoria).let { c -> cadastros.observarSubcategorias().first().filter { it.categoriaId == c.id } }

        suspend fun todos() = lancamentos.observarTodos().first().sortedBy { it.id }

        suspend fun saida(
            id: String,
            conta: String,
        ) = lancamentos.salvar(
            Lancamento(
                id,
                LocalDate(2026, 3, 10),
                TipoLancamento.SAIDA,
                conta(conta).id,
                null,
                id,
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
        a.criar()
        assertIs<ResultadoArquivo.Ok>(b.ligar())
    }

    private suspend fun sincronizarTudo() = listOf(a, b, a, b).forEach { assertIs<ResultadoArquivo.Ok>(it.sync.atualizar()) }

    @Test
    fun `duas contas antigas renomeadas para o mesmo nome viram uma so, com os lancamentos das duas`() =
        runTest {
            ligarOsDois()
            a.saida("l1", "Nubank")
            b.saida("l2", "Inter")
            a.cadastros.salvarConta(a.conta("Nubank").copy(nome = "Principal"))
            b.cadastros.salvarConta(b.conta("Inter").copy(nome = "Principal"))
            sincronizarTudo()
            listOf(a, b).forEach { x ->
                assertEquals(9, x.contas().size)
                assertEquals(setOf(x.conta("Principal").id), x.todos().map { it.contaId }.toSet())
            }
            assertEquals(a.todos(), b.todos())
        }

    @Test
    fun `lancamento feito sem rede na conta que saiu vai para a que ficou`() =
        runTest {
            ligarOsDois()
            a.cadastros.salvarConta(a.conta("Nubank").copy(nome = "Principal"))
            b.cadastros.salvarConta(b.conta("Inter").copy(nome = "Principal"))
            a.sync.atualizar()
            b.sync.atualizar()
            // A ainda não sabe da união e continua usando as duas contas.
            a.saida("l1", "Principal")
            a.saida("l2", "Inter")
            sincronizarTudo()
            listOf(a, b).forEach { x -> assertEquals(setOf(x.conta("Principal").id), x.todos().map { it.contaId }.toSet()) }
        }

    @Test
    fun `subcategorias novas iguais em categorias que se juntam viram uma so`() =
        runTest {
            ligarOsDois()
            val saude = b.categoria("Transporte")
            b.cadastros.salvarCategoria(Categoria("pets-b", "Pets", TipoCategoria.DESPESA))
            b.cadastros.salvarSubcategoria(Subcategoria("sub-b", "pets-b", "Ração"))
            b.cadastros.salvarSubcategoria(Subcategoria("sub-s", saude.id, "Ração"))
            a.cadastros.salvarCategoria(a.categoria("Transporte").copy(nome = "Pets"))
            sincronizarTudo()
            listOf(a, b).forEach { x -> assertEquals(1, x.subcategorias("Pets").size) }
            assertEquals(a.subcategorias("Pets"), b.subcategorias("Pets"))
        }

    private companion object {
        const val URI = "content://drive/1"
        const val SENHA = "senha-forte"
    }
}
