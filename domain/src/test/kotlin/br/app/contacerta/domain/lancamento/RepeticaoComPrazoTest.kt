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

/** Repetição por um prazo (spec 014, US1). */
class RepeticaoComPrazoTest {
    private val repo = LancamentoRepositoryFake()
    private val gerar = GerarRepeticoes(repo)

    private fun contrato(
        data: LocalDate,
        ate: LocalDate?,
    ) = Lancamento(
        "s",
        data,
        TipoLancamento.ENTRADA,
        "c",
        descricao = "Contrato",
        categoriaId = "sal",
        grupoId = "g",
        entrada = Money(3_000_00),
        repetirDia = data.day,
        repetirAte = ate,
    )

    private fun datas() = repo.ativos.value.values.map { it.data }.sorted()

    @Test
    fun `seis meses criam seis lancamentos mesmo com o app fechado por um ano`() =
        runTest {
            repo.salvar(contrato(LocalDate(2027, 1, 10), PrazoRepeticao.ate(LocalDate(2027, 1, 10), 6)))
            gerar(LocalDate(2028, 1, 10))
            val esperadas = (1..6).map { LocalDate(2027, it, 10) }
            assertEquals(esperadas, datas())
            // A série termina limpa: nenhum lançamento continua marcado para repetir.
            assertTrue(repo.obterRepetindo().isEmpty())
        }

    @Test
    fun `sem prazo continua todo mes`() =
        runTest {
            repo.salvar(contrato(LocalDate(2027, 1, 10), null))
            gerar(LocalDate(2027, 12, 10))
            assertEquals(12, datas().size)
            assertEquals(LocalDate(2027, 12, 10), repo.obterRepetindo().single().data)
        }

    @Test
    fun `a copia leva o prazo ate o ultimo mes`() =
        runTest {
            val ate = PrazoRepeticao.ate(LocalDate(2027, 1, 31), 3)
            repo.salvar(contrato(LocalDate(2027, 1, 31), ate))
            gerar(LocalDate(2027, 2, 28))
            val copia = repo.obterRepetindo().single()
            assertEquals(LocalDate(2027, 2, 28), copia.data)
            assertEquals(ate, copia.repetirAte)
            gerar(LocalDate(2027, 3, 31))
            assertEquals(listOf(LocalDate(2027, 1, 31), LocalDate(2027, 2, 28), LocalDate(2027, 3, 31)), datas())
            assertNull(repo.obter(repo.ativos.value.values.maxBy { it.data }.id)!!.repetirAte)
        }

    @Test
    fun `prazo em meses vira o ultimo dia do ultimo mes e volta para meses restantes`() {
        assertEquals(LocalDate(2027, 6, 30), PrazoRepeticao.ate(LocalDate(2027, 1, 10), 6))
        assertEquals(LocalDate(2027, 12, 31), PrazoRepeticao.ate(LocalDate(2027, 1, 10), 12))
        assertEquals(LocalDate(2028, 2, 29), PrazoRepeticao.ate(LocalDate(2027, 3, 31), 12))
        assertEquals(6, PrazoRepeticao.mesesRestantes(LocalDate(2027, 1, 10), LocalDate(2027, 6, 30)))
        assertEquals(1, PrazoRepeticao.mesesRestantes(LocalDate(2027, 6, 10), LocalDate(2027, 6, 30)))
    }

    @Test
    fun `texto do prazo aceita de 1 a 120 meses e vazio e sem fim`() {
        assertEquals(PrazoRepeticao.Leitura.SemFim, PrazoRepeticao.ler(""))
        assertEquals(PrazoRepeticao.Leitura.Meses(6), PrazoRepeticao.ler("6"))
        assertEquals(PrazoRepeticao.Leitura.Invalido, PrazoRepeticao.ler("0"))
        assertEquals(PrazoRepeticao.Leitura.Invalido, PrazoRepeticao.ler("121"))
    }
}
