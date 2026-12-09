package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Modalidade
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.testutil.Fabrica
import br.app.contacerta.domain.testutil.LancamentoRepositoryFake
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Compras parceladas (spec 006, US2). */
class ParcelamentoTest {
    private val repo = LancamentoRepositoryFake()
    private var seq = 0
    private val salvar = SalvarLancamento(repo) { "id${++seq}" }
    private val contexto = ContextoCadastros(Fabrica.contas, Fabrica.categorias, Fabrica.subcategorias)
    private val compra =
        FormularioLancamento(
            tipo = TipoLancamento.SAIDA,
            data = LocalDate(2026, 1, 31),
            contaId = Fabrica.nubank.id,
            descricao = "Geladeira",
            categoriaId = Fabrica.alimentacao.id,
            grupoId = Fabrica.necessidades.id,
            valorTexto = "100,00",
            parcelasTexto = "3",
        ).comForma(FormaTransacao.CREDITO).comModalidade(Modalidade.PARCELADO)

    private fun parcelas() = repo.ativos.value.values.sortedBy { it.parcela }

    @Test
    fun `total dividido com os centavos na primeira, uma parcela por mes`() =
        runTest {
            assertEquals(listOf(Money(34), Money(33), Money(33)), Parcelamento.dividir(Money(100), 3))
            assertEquals(ResultadoSalvar.Sucesso, salvar(compra, contexto))
            val p = parcelas()
            assertEquals(listOf(Money(33_34), Money(33_33), Money(33_33)), p.map { it.saida })
            assertEquals(listOf(LocalDate(2026, 1, 31), LocalDate(2026, 2, 28), LocalDate(2026, 3, 31)), p.map { it.data })
            assertEquals(listOf(1, 2, 3), p.map { it.parcela })
            assertTrue(p.all { it.parcelas == 3 && it.parcelamentoId == p[0].parcelamentoId && it.descricao == "Geladeira" })
        }

    @Test
    fun `quantidade invalida nao grava, e so a saida pode ser parcelada`() =
        runTest {
            val r = salvar(compra.copy(parcelasTexto = "1"), contexto)
            assertIs<ResultadoSalvar.Invalido>(r)
            assertEquals(ErroCampo.PARCELAS_INVALIDAS, r.erros[CampoLancamento.PARCELAS])
            assertEquals(Modalidade.NA_HORA, compra.copy(tipo = TipoLancamento.ENTRADA).comForma(FormaTransacao.CREDITO).modalidade)
        }

    @Test
    fun `editar a segunda parcela vale para ela e as proximas, cada uma na sua data`() =
        runTest {
            salvar(compra, contexto)
            val segunda = parcelas()[1]
            val form = CarregarFormulario(repo)(segunda.id)!!
            assertEquals(2 to 3, form.parcela to form.parcelas)
            salvar(form.copy(descricao = "Geladeira nova", valorTexto = "40,00"), contexto, segunda.id, EscopoParcela.PROXIMAS)
            val p = parcelas()
            assertEquals(listOf("Geladeira", "Geladeira nova", "Geladeira nova"), p.map { it.descricao })
            assertEquals(listOf(Money(33_34), Money(40_00), Money(40_00)), p.map { it.saida })
            assertEquals(LocalDate(2026, 3, 31), p[2].data)
        }

    @Test
    fun `excluir so esta, as proximas ou todas`() =
        runTest {
            salvar(compra, contexto)
            val excluir = ExcluirLancamento(repo)
            excluir(parcelas()[2].id)
            assertEquals(2, parcelas().size)
            excluir(parcelas()[0].id, EscopoParcela.TODAS)
            assertTrue(parcelas().isEmpty())
        }

    @Test
    fun `duplicar uma parcela cria um gasto a vista`() =
        runTest {
            salvar(compra, contexto)
            val copia = CarregarFormulario(repo)(parcelas()[0].id, duplicarCom = LocalDate(2026, 5, 1))!!
            assertEquals(Modalidade.NA_HORA to null, copia.modalidade to copia.parcela)
        }
}
