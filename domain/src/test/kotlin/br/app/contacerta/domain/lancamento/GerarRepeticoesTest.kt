package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.LancamentoRepositoryFake
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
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
    fun `sem fim cria os 12 meses seguintes e a marca fica so no ultimo (spec 021)`() =
        runTest {
            repo.salvar(aluguel(LocalDate(2026, 11, 10)))
            gerar(LocalDate(2026, 11, 10))
            gerar(LocalDate(2026, 11, 10))
            assertEquals((0..12).map { LocalDate(2026, 11, 10).plus(it, DateTimeUnit.MONTH) }, datas())
            assertNull(repo.obter("a")!!.repetirDia)
            val ultimo = repo.obterRepetindo().single()
            assertEquals(LocalDate(2027, 11, 10), ultimo.data)
            assertEquals(Money(1_500_00), ultimo.saida)
            assertTrue(
                repo.ativos.value.values.filter {
                    it.id != "a"
                }.all { it.serieId == "a" },
                "as cópias de uma série antiga levam o id dela",
            )
        }

    @Test
    fun `com o tempo a serie anda para manter 12 meses a frente`() =
        runTest {
            repo.salvar(aluguel(LocalDate(2026, 11, 10)))
            gerar(LocalDate(2026, 11, 10))
            gerar(LocalDate(2027, 1, 20))
            assertEquals(LocalDate(2028, 1, 10), datas().last())
            assertEquals(15, datas().size)
        }

    @Test
    fun `o dia 31 volta depois de fevereiro`() =
        runTest {
            repo.salvar(aluguel(LocalDate(2026, 12, 31)))
            gerar(LocalDate(2026, 12, 31))
            val esperadas = listOf(LocalDate(2026, 12, 31), LocalDate(2027, 1, 31), LocalDate(2027, 2, 28), LocalDate(2027, 3, 31))
            assertEquals(esperadas, datas().take(4))
        }

    @Test
    fun `aparelhos diferentes criam as mesmas copias`() =
        runTest {
            val outro = LancamentoRepositoryFake()
            listOf(repo, outro).forEach {
                it.salvar(aluguel(LocalDate(2026, 10, 5)))
                GerarRepeticoes(it)(LocalDate(2026, 12, 5))
            }
            assertEquals(repo.ativos.value.keys, outro.ativos.value.keys)
            // Marcar de novo um mês antigo não duplica o que já existe.
            val total = repo.ativos.value.size
            repo.salvar(aluguel(LocalDate(2026, 10, 5)))
            gerar(LocalDate(2026, 12, 5))
            assertEquals(total, repo.ativos.value.size)
        }

    @Test
    fun `transferencia copia os dois lados com a mesma ligacao`() =
        runTest {
            val saida =
                aluguel(
                    LocalDate(2026, 11, 1),
                ).copy(tipo = TipoLancamento.TRANSFERENCIA, saida = Money.ZERO, transfSaida = Money(5_00), transferenciaId = "t")
            repo.salvarTransferencia(saida, saida.copy(id = "b", contaId = "p", transfSaida = Money.ZERO, transfEntrada = Money(5_00)))
            gerar(LocalDate(2026, 11, 1))
            val par = repo.obterRepetindo()
            assertEquals(2, par.size)
            assertEquals(1, par.map { it.transferenciaId }.distinct().size)
            assertTrue(par.none { it.transferenciaId == "t" })
            assertEquals(setOf("c", "p"), par.map { it.contaId }.toSet())
            assertEquals(26, repo.ativos.value.size)
            assertEquals(setOf("t"), repo.ativos.value.values.filter { it.transferenciaId != "t" }.map { it.serieId }.toSet())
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
