package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.LancamentoRepositoryFake
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Repetição mensal (spec 003, FR-011). */
class GerarRepeticoesTest {
    private val repo = LancamentoRepositoryFake()
    private val gerar = GerarRepeticoes(repo)

    private fun aluguel(
        data: LocalDate,
        dia: Int? = data.day,
    ) = Lancamento(
        "a",
        data,
        TipoLancamento.SAIDA,
        "c",
        descricao = "Aluguel",
        categoriaId = "m",
        grupoId = "g",
        saida = Money(1_500_00),
        repetirDia = dia,
    )

    private fun datas() = repo.ativos.value.values.map { it.data }.sorted()

    @Test
    fun `copia so quando a data chega e a marca passa para a copia`() =
        runTest {
            repo.salvar(aluguel(LocalDate(2026, 11, 10)))
            gerar(LocalDate(2026, 12, 9))
            assertEquals(1, repo.ativos.value.size)
            gerar(LocalDate(2026, 12, 10))
            gerar(LocalDate(2026, 12, 10))
            assertEquals(listOf(LocalDate(2026, 11, 10), LocalDate(2026, 12, 10)), datas())
            assertNull(repo.obter("a")!!.repetirDia)
            val copia = repo.obterRepetindo().single()
            assertEquals(LocalDate(2026, 12, 10), copia.data)
            assertEquals(Money(1_500_00), copia.saida)
        }

    @Test
    fun `meses sem abrir o app sao completados e o dia 31 volta depois de fevereiro`() =
        runTest {
            repo.salvar(aluguel(LocalDate(2026, 12, 31)))
            gerar(LocalDate(2027, 4, 1))
            val esperadas = listOf(LocalDate(2026, 12, 31), LocalDate(2027, 1, 31), LocalDate(2027, 2, 28), LocalDate(2027, 3, 31))
            assertEquals(esperadas, datas())
        }

    @Test
    fun `excluir ou desmarcar o mais recente encerra`() =
        runTest {
            repo.salvar(aluguel(LocalDate(2026, 10, 5)))
            gerar(LocalDate(2026, 11, 5))
            repo.excluir(repo.obterRepetindo().single().id)
            gerar(LocalDate(2027, 5, 5))
            assertEquals(listOf(LocalDate(2026, 10, 5)), datas())
        }

    @Test
    fun `aparelhos diferentes criam a mesma copia`() =
        runTest {
            val outro = LancamentoRepositoryFake()
            listOf(repo, outro).forEach {
                it.salvar(aluguel(LocalDate(2026, 10, 5)))
                GerarRepeticoes(it)(LocalDate(2026, 12, 5))
            }
            assertEquals(repo.ativos.value.keys, outro.ativos.value.keys)
            // Marcar de novo um mês antigo não duplica o que já existe.
            repo.salvar(aluguel(LocalDate(2026, 10, 5)))
            gerar(LocalDate(2026, 12, 5))
            assertEquals(3, repo.ativos.value.size)
        }

    @Test
    fun `transferencia copia os dois lados com a mesma ligacao`() =
        runTest {
            val saida =
                aluguel(
                    LocalDate(2026, 11, 1),
                ).copy(tipo = TipoLancamento.TRANSFERENCIA, saida = Money.ZERO, transfSaida = Money(5_00), transferenciaId = "t")
            repo.salvarTransferencia(saida, saida.copy(id = "b", contaId = "p", transfSaida = Money.ZERO, transfEntrada = Money(5_00)))
            gerar(LocalDate(2026, 12, 1))
            val par = repo.obterRepetindo()
            assertEquals(2, par.size)
            assertEquals(1, par.map { it.transferenciaId }.distinct().size)
            assertTrue(par.none { it.transferenciaId == "t" })
            assertEquals(setOf("c", "p"), par.map { it.contaId }.toSet())
        }

    @Test
    fun `editar mantem o dia original e duplicar nao repete`() =
        runTest {
            repo.salvar(aluguel(LocalDate(2027, 2, 28), dia = 31))
            val carregar = CarregarFormulario(repo)
            assertTrue(carregar("a")!!.repetir)
            assertEquals(false, carregar("a", duplicarCom = LocalDate(2027, 3, 1))!!.repetir)
            assertEquals(LocalDate(2027, 3, 31), GerarRepeticoes.proximaData(repo.obter("a")!!))
        }
}
