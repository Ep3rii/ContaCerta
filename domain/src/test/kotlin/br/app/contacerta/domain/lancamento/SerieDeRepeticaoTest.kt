package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.Fabrica
import br.app.contacerta.domain.testutil.LancamentoRepositoryFake
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Série de repetição criada inteira, editada e excluída com alcance (spec 021, R4). */
class SerieDeRepeticaoTest {
    private val repo = LancamentoRepositoryFake()
    private var seq = 0
    private val salvar = SalvarLancamento(repo) { "id${++seq}" }
    private val gerar = GerarRepeticoes(repo)
    private val excluir = ExcluirLancamento(repo)
    private val contexto = ContextoCadastros(Fabrica.contas, Fabrica.categorias, Fabrica.subcategorias)
    private val hoje = LocalDate(2027, 1, 10)
    private val aluguel =
        FormularioLancamento(
            tipo = TipoLancamento.SAIDA,
            data = hoje,
            contaId = Fabrica.nubank.id,
            descricao = "Aluguel",
            categoriaId = Fabrica.alimentacao.id,
            grupoId = Fabrica.necessidades.id,
            valorTexto = "1500,00",
            repetir = true,
            repetirMesesTexto = "6",
        )

    private suspend fun criarSerie() {
        salvar(aluguel, contexto)
        gerar(hoje)
    }

    private fun serie() = repo.ativos.value.values.sortedBy { it.data }

    @Test
    fun `salvar com prazo cria a serie inteira ligada pelo mesmo id`() =
        runTest {
            criarSerie()
            val s = serie()
            assertEquals(6, s.size)
            assertEquals(1, s.map { it.serieId }.toSet().size)
            assertNotNull(s.first().serieId)
            assertEquals(LocalDate(2027, 6, 10), s.last().data)
        }

    @Test
    fun `editar so este muda um mes e mantem a serie`() =
        runTest {
            criarSerie()
            val terceiro = serie()[2]
            val form = CarregarFormulario(repo)(terceiro.id)!!
            assertTrue(form.repetir)
            assertTrue(form.emSerie)
            salvar(form.copy(valorTexto = "1600,00"), contexto, terceiro.id, EscopoParcela.SO_ESTA)
            assertEquals(listOf(1_500_00L, 1_500_00, 1_600_00, 1_500_00, 1_500_00, 1_500_00), serie().map { it.saida.cents })
            assertEquals(terceiro.serieId, repo.obter(terceiro.id)!!.serieId)
        }

    @Test
    fun `editar este e os proximos leva o valor para os seguintes, cada um na sua data`() =
        runTest {
            criarSerie()
            val terceiro = serie()[2]
            val form = CarregarFormulario(repo)(terceiro.id)!!
            salvar(form.copy(valorTexto = "1600,00", descricao = "Aluguel novo"), contexto, terceiro.id, EscopoParcela.PROXIMAS)
            val s = serie()
            assertEquals(listOf(1_500_00L, 1_500_00, 1_600_00, 1_600_00, 1_600_00, 1_600_00), s.map { it.saida.cents })
            assertEquals((1..6).map { LocalDate(2027, it, 10) }, s.map { it.data })
            assertEquals("Aluguel", s[1].descricao)
            assertEquals("Aluguel novo", s[5].descricao)
        }

    @Test
    fun `desligar a repeticao com este e os proximos encerra a serie ali`() =
        runTest {
            criarSerie()
            val terceiro = serie()[2]
            val form = CarregarFormulario(repo)(terceiro.id)!!
            salvar(form.copy(repetir = false), contexto, terceiro.id, EscopoParcela.PROXIMAS)
            assertEquals((1..3).map { LocalDate(2027, it, 10) }, serie().map { it.data })
            assertTrue(repo.obterRepetindo().isEmpty())
        }

    @Test
    fun `excluir so este deixa os outros, e a serie sem fim continua mesmo sem o ultimo mes`() =
        runTest {
            salvar(aluguel.copy(repetirMesesTexto = ""), contexto)
            gerar(hoje)
            assertEquals(13, serie().size)
            val ultimo = repo.obterRepetindo().single()
            excluir(ultimo.id, EscopoParcela.SO_ESTA)
            // A série anda um mês antes de apagar o último, para a repetição não parar.
            assertEquals(LocalDate(2028, 2, 10), repo.obterRepetindo().single().data)
            assertNull(repo.obter(ultimo.id))
            val meio = serie()[3]
            excluir(meio.id, EscopoParcela.SO_ESTA)
            assertEquals(12, serie().size)
            assertNull(repo.obter(meio.id))
        }

    @Test
    fun `excluir este e os proximos encerra, e todos apaga a serie`() =
        runTest {
            salvar(aluguel.copy(repetirMesesTexto = ""), contexto)
            gerar(hoje)
            val quarto = serie()[3]
            val excluidos = excluir(quarto.id, EscopoParcela.PROXIMAS)
            assertEquals(10, excluidos.size)
            assertEquals((1..3).map { LocalDate(2027, it, 10) }, serie().map { it.data })
            assertTrue(repo.obterRepetindo().isEmpty(), "a série acaba: nada continua repetindo")
            gerar(LocalDate(2027, 6, 1))
            assertEquals(3, serie().size)
            excluir(serie().first().id, EscopoParcela.TODAS)
            assertTrue(serie().isEmpty())
        }

    @Test
    fun `nada da serie futura entra como desfazer ao salvar`() =
        runTest {
            val r = salvar(aluguel, contexto)
            assertNull((r as ResultadoSalvar.Sucesso).desfazer)
            assertEquals(Money(1_500_00), repo.ativos.value.values.single().saida)
        }
}
