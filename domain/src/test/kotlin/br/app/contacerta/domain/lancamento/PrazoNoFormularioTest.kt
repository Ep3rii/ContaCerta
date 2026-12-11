package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.Fabrica
import br.app.contacerta.domain.testutil.LancamentoRepositoryFake
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Prazo da repetição no formulário (spec 014, US1). */
class PrazoNoFormularioTest {
    private val repo = LancamentoRepositoryFake()
    private var seq = 0
    private val salvar = SalvarLancamento(repo) { "id${++seq}" }
    private val contexto = ContextoCadastros(Fabrica.contas, Fabrica.categorias, Fabrica.subcategorias)
    private val saida =
        FormularioLancamento(
            tipo = TipoLancamento.SAIDA,
            data = LocalDate(2026, 3, 10),
            contaId = Fabrica.nubank.id,
            descricao = "Academia",
            categoriaId = Fabrica.alimentacao.id,
            subcategoriaId = Fabrica.mercado.id,
            grupoId = Fabrica.necessidades.id,
            valorTexto = "120,00",
            repetir = true,
        )

    @Test
    fun `seis meses guardam o ultimo dia do sexto mes`() =
        runTest {
            salvar(saida.copy(repetirMesesTexto = "6"), contexto)
            val l = repo.ativos.value.values.single()
            assertEquals(10, l.repetirDia)
            assertEquals(LocalDate(2026, 8, 31), l.repetirAte)
        }

    @Test
    fun `vazio repete sem fim`() =
        runTest {
            salvar(saida, contexto)
            val l = repo.ativos.value.values.single()
            assertEquals(10, l.repetirDia)
            assertNull(l.repetirAte)
        }

    @Test
    fun `um mes so nao repete`() =
        runTest {
            salvar(saida.copy(repetirMesesTexto = "1"), contexto)
            val l = repo.ativos.value.values.single()
            assertNull(l.repetirDia)
            assertNull(l.repetirAte)
        }

    @Test
    fun `zero ou mais de 120 meses e invalido`() =
        runTest {
            listOf("0", "121").forEach { texto ->
                val r = salvar(saida.copy(repetirMesesTexto = texto), contexto)
                assertIs<ResultadoSalvar.Invalido>(r)
                assertEquals(ErroCampo.PRAZO_INVALIDO, r.erros[CampoLancamento.REPETIR_MESES])
            }
            assertTrue(repo.ativos.value.isEmpty())
        }

    @Test
    fun `sem repetir o prazo digitado e ignorado`() =
        runTest {
            salvar(saida.copy(repetir = false, repetirMesesTexto = "0"), contexto)
            assertNull(repo.ativos.value.values.single().repetirAte)
        }

    @Test
    fun `editar mostra os meses que faltam`() =
        runTest {
            salvar(saida.copy(repetirMesesTexto = "6"), contexto)
            val f = CarregarFormulario(repo)(repo.ativos.value.keys.single())!!
            assertTrue(f.repetir)
            assertEquals("6", f.repetirMesesTexto)
        }

    @Test
    fun `transferencia leva o prazo nos dois lados`() =
        runTest {
            val transferencia =
                FormularioLancamento(
                    tipo = TipoLancamento.TRANSFERENCIA,
                    data = LocalDate(2026, 3, 10),
                    contaId = Fabrica.inter.id,
                    contaDestinoId = Fabrica.bb.id,
                    descricao = "Reserva",
                    categoriaId = Fabrica.transfSaida.id,
                    grupoId = Fabrica.transferencia.id,
                    valorTexto = "500,00",
                    repetir = true,
                    repetirMesesTexto = "12",
                )
            salvar(transferencia, contexto)
            assertEquals(setOf(LocalDate(2027, 2, 28)), repo.ativos.value.values.map { it.repetirAte }.toSet())
        }
}
