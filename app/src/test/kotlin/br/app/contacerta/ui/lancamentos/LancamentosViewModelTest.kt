package br.app.contacerta.ui.lancamentos

import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.lancamento.ExcluirLancamento
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.testutil.CadastroRepositoryFake
import br.app.contacerta.testutil.Dados
import br.app.contacerta.testutil.LancamentoRepositoryFake
import br.app.contacerta.testutil.PreferenciasRepositoryFake
import br.app.contacerta.testutil.ResumoRepositoryFake
import br.app.contacerta.ui.periodo.ControlePeriodo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LancamentosViewModelTest {
    private val hoje = LocalDate(2026, 3, 15)
    private val lancamentos = LancamentoRepositoryFake()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun l(
        id: String,
        data: LocalDate = LocalDate(2026, 3, 10),
        entrada: Long = 0,
        saida: Long = 0,
        te: Long = 0,
        ts: Long = 0,
        tid: String? = null,
        conta: String = Dados.nubank.id,
        vinc: String? = null,
        tipo: TipoLancamento = TipoLancamento.SAIDA,
    ) = Lancamento(
        id,
        data,
        tipo,
        conta,
        vinc,
        "Desc $id",
        Dados.alimentacao.id,
        null,
        Dados.necessidades.id,
        Money(entrada),
        Money(saida),
        Money(te),
        Money(ts),
        transferenciaId = tid,
        ehTransferencia = tid != null,
    )

    @Test
    fun `transferencia aparece uma vez com origem e destino, futuro marcado`() {
        val itens =
            LancamentosViewModel.paraItens(
                listOf(
                    l(
                        "s",
                        ts = 500_00,
                        tid = "t",
                        conta = Dados.inter.id,
                        vinc = Dados.nubank.id,
                        tipo = TipoLancamento.TRANSFERENCIA,
                    ),
                    l(
                        "e",
                        te = 500_00,
                        tid = "t",
                        conta = Dados.nubank.id,
                        vinc = Dados.inter.id,
                        tipo = TipoLancamento.TRANSFERENCIA,
                    ),
                    l("f", data = LocalDate(2026, 3, 25), saida = 10_00),
                    l("r", entrada = 100_00, tipo = TipoLancamento.ENTRADA),
                    l("m", entrada = 5_00, saida = 7_00, tipo = TipoLancamento.MISTO),
                ),
                listOf(Dados.nubank, Dados.inter),
                listOf(Dados.alimentacao),
                hoje,
            )
        assertEquals(4, itens.size)
        val t = itens.single { it.tipo == TipoItem.TRANSFERENCIA }
        assertEquals("s", t.id)
        assertEquals("Inter" to "Nubank", t.transferenciaDePara)
        assertTrue(itens.single { it.id == "f" }.futuro)
        assertEquals(TipoItem.ENTRADA, itens.single { it.id == "r" }.tipo)
        assertEquals(Money(-2_00), itens.single { it.id == "m" }.valor)
    }

    @Test
    fun `confirmar exclusao emite evento com os excluidos e cancelar nao exclui`() =
        runTest {
            lancamentos.salvar(l("a", saida = 1))
            val cadastros = CadastroRepositoryFake()
            val periodo = ControlePeriodo(PreferenciasRepositoryFake(), ResumoRepositoryFake(lancamentos, cadastros), Hoje { hoje })
            val vm = LancamentosViewModel(lancamentos, cadastros, ExcluirLancamento(lancamentos), Hoje { hoje }, periodo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            val item = vm.estado.value.itens.single()
            vm.pedirExclusao(item)
            assertEquals(item, vm.estado.value.confirmandoExclusao)
            vm.confirmarExclusao()
            val evento = vm.eventos.first()
            assertIs<EventoLista.Excluido>(evento)
            assertTrue(vm.estado.value.itens.isEmpty())
            assertEquals(listOf("a"), evento.excluidos.map { it.id })

            lancamentos.salvar(l("b", saida = 1))
            vm.pedirExclusao(vm.estado.value.itens.single())
            vm.cancelarExclusao()
            assertEquals(null, vm.estado.value.confirmandoExclusao)
            assertEquals(1, vm.estado.value.itens.size)
        }

    @Test
    fun `lista respeita o periodo global (US2-6)`() =
        runTest {
            lancamentos.salvar(l("mar", data = LocalDate(2026, 3, 10), saida = 1))
            lancamentos.salvar(l("abr", data = LocalDate(2026, 4, 10), saida = 1))
            val cadastros = CadastroRepositoryFake()
            val prefs = PreferenciasRepositoryFake()
            val periodo = ControlePeriodo(prefs, ResumoRepositoryFake(lancamentos, cadastros), Hoje { hoje })
            val vm = LancamentosViewModel(lancamentos, cadastros, ExcluirLancamento(lancamentos), Hoje { hoje }, periodo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            assertEquals(2, vm.estado.value.itens.size)
            vm.escolherMes(4)
            assertEquals(listOf("abr"), vm.estado.value.itens.map { it.id })
            vm.escolherMes(5)
            assertTrue(vm.estado.value.itens.isEmpty())
            assertTrue(vm.estado.value.vazioSoNoPeriodo)
        }
}
