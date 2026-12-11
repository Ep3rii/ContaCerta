package br.app.contacerta.ui.visaogeral

import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.Agrupamento
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.testutil.CadastroRepositoryFake
import br.app.contacerta.testutil.ConfigRepositoryFake
import br.app.contacerta.testutil.Dados
import br.app.contacerta.testutil.LancamentoRepositoryFake
import br.app.contacerta.testutil.PreferenciasRepositoryFake
import br.app.contacerta.testutil.RelatorioRepositoryFake
import br.app.contacerta.testutil.ResumoRepositoryFake
import br.app.contacerta.ui.periodo.ControlePeriodo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** T061 — período persistido, indicadores e estados vazio/carregado. */
@OptIn(ExperimentalCoroutinesApi::class)
class VisaoGeralViewModelTest {
    private val hoje = Hoje { LocalDate(2026, 12, 4) }
    private val lancamentos = LancamentoRepositoryFake()
    private val cadastros = CadastroRepositoryFake()
    private val prefs = PreferenciasRepositoryFake()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm() =
        VisaoGeralViewModel(
            ControlePeriodo(prefs, ResumoRepositoryFake(lancamentos, cadastros), hoje),
            ResumoRepositoryFake(lancamentos, cadastros),
            fontes(),
        )

    private fun fontes() =
        FontesRelatorio(
            RelatorioRepositoryFake(lancamentos),
            ResumoRepositoryFake(lancamentos, cadastros),
            cadastros,
            ConfigRepositoryFake(),
            hoje,
        )

    private suspend fun lancar(
        id: String,
        data: LocalDate,
        entrada: Long = 0,
        saida: Long = 0,
    ) = lancamentos.salvar(
        Lancamento(
            id = id,
            data = data,
            tipo = if (entrada > 0) TipoLancamento.ENTRADA else TipoLancamento.SAIDA,
            contaId = Dados.nubank.id,
            descricao = id,
            categoriaId = if (entrada > 0) Dados.receitas.id else Dados.alimentacao.id,
            grupoId = Dados.necessidades.id,
            entrada = Money(entrada),
            saida = Money(saida),
        ),
    )

    @Test
    fun `sem lancamentos mostra estado vazio`() =
        runTest {
            val vm = vm()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            assertTrue(vm.estado.value.vazio)
            assertEquals(Periodo.TODOS, vm.estado.value.periodo)
        }

    @Test
    fun `indicadores do periodo e periodo lembrado nas preferencias (US2-1, US2-6)`() =
        runTest {
            lancar("sal", LocalDate(2026, 3, 5), entrada = 10_000_00)
            lancar("mer", LocalDate(2026, 3, 10), saida = 487_30)
            lancar("fev", LocalDate(2026, 2, 10), saida = 100_00)
            val vm = vm()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            vm.escolherMes(3)
            val s = vm.estado.value
            assertEquals(Periodo(3, 2026), s.periodo)
            assertEquals(Money(10_000_00), s.resumo.receitas)
            assertEquals(Money(487_30), s.resumo.despesas)
            assertEquals(Money(9_512_70), s.resumo.resultado)
            assertEquals(2, s.resumo.quantidade)
            assertEquals(listOf("Alimentação"), s.categorias.map { it.nome })
            assertEquals(Agrupamento.SEMANA, s.grafico!!.agrupamento)
            assertEquals(3, prefs.estado.value.periodoMes)
            assertEquals(2026, prefs.estado.value.periodoAno)
            assertFalse(s.vazio)
        }

    @Test
    fun `semana filtra pelos sete dias e fica lembrada (spec 003)`() =
        runTest {
            lancar("sal", LocalDate(2026, 3, 1), entrada = 100_00)
            lancar("mer", LocalDate(2026, 3, 7), saida = 30_00)
            lancar("fora", LocalDate(2026, 3, 8), saida = 5_00)
            val vm = vm()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            prefs.atualizar { it.copy(periodoInicio = LocalDate(2026, 3, 1)) }
            assertEquals(Money(70_00), vm.estado.value.resumo.resultado)
            assertEquals(Agrupamento.DIA, vm.estado.value.grafico!!.agrupamento)
            vm.mover(1)
            assertEquals(LocalDate(2026, 3, 8), prefs.estado.value.periodoInicio)
            assertEquals(Money(5_00), vm.estado.value.resumo.despesas)
            vm.escolherDatas(LocalDate(2026, 3, 7), LocalDate(2026, 3, 8))
            assertEquals(Money(35_00), vm.estado.value.resumo.despesas)
            assertEquals(LocalDate(2026, 3, 8), prefs.estado.value.periodoFim)
            vm.escolherModo(ModoPeriodo.TUDO)
            assertEquals(null, prefs.estado.value.periodoInicio)
            assertEquals(null, prefs.estado.value.periodoFim)
        }

    @Test
    fun `ano Todos zera o mes e periodo sem despesas tem graficos vazios (US2-5)`() =
        runTest {
            lancar("sal", LocalDate(2026, 3, 5), entrada = 100_00)
            val vm = vm()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            vm.escolherMes(3)
            assertTrue(vm.estado.value.semDespesas)
            vm.escolherAno(0)
            assertEquals(Periodo.TODOS, vm.estado.value.periodo)
        }

    @Test
    fun `setas e modos mudam o periodo global (spec 003)`() =
        runTest {
            lancar("sal", LocalDate(2026, 3, 5), entrada = 100_00)
            val vm = vm()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            vm.escolherModo(ModoPeriodo.MES)
            vm.mover(1)
            assertEquals(Periodo(1, 2027), vm.estado.value.periodo)
            vm.escolherModo(ModoPeriodo.ANO)
            vm.mover(-1)
            assertEquals(Periodo(0, 2026), vm.estado.value.periodo)
            vm.escolherModo(ModoPeriodo.TUDO)
            assertEquals(Periodo.TODOS, vm.estado.value.periodo)
        }

    @Test
    fun `mes sem lancamentos com dados em outros meses mostra indicadores zerados e grafico vazio (R5)`() =
        runTest {
            lancar("sal", LocalDate(2026, 3, 5), entrada = 100_00)
            val vm = vm()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            vm.escolherMes(4)
            val s = vm.estado.value
            assertFalse(s.vazio)
            assertEquals(0, s.resumo.quantidade)
            assertTrue(s.grafico!!.semValores, "abril sem lançamentos: gráfico vazio")
        }

    @Test
    fun `falha ao ler o banco vira estado de erro e tentar novamente recarrega (R8)`() =
        runTest {
            val vm =
                VisaoGeralViewModel(
                    ControlePeriodo(prefs, ResumoRepositoryFake(lancamentos, cadastros), hoje),
                    ResumoRepositoryFake(lancamentos, cadastros, falhar = true),
                    fontes(),
                )
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            assertTrue(vm.estado.value.erro)
            assertFalse(vm.estado.value.vazio)
            vm.tentarNovamente()
            assertTrue(vm.estado.value.erro)
        }

    @Test
    fun `relatorio do mes compara com o anterior e lista os maiores gastos (spec 014)`() =
        runTest {
            lancar("salario-nov", LocalDate(2026, 11, 1), entrada = 400_000)
            lancar("salario", LocalDate(2026, 12, 1), entrada = 500_000)
            lancar("mercado", LocalDate(2026, 12, 2), saida = 30_000)
            lancar("feira", LocalDate(2026, 12, 3), saida = 10_000)
            val vm = vm()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            vm.escolherModo(ModoPeriodo.MES)
            val r = vm.estado.value.relatorio
            assertEquals(25, r.receitas.percentual)
            assertEquals(listOf("mercado", "feira"), r.maioresGastos.map { it.descricao })
            assertEquals(Money(500_000), r.receitasPorCategoria.single().valor)
            assertEquals(6, r.compromissos.size)
            assertEquals(Money(500_000), vm.estado.value.regra?.receitas)
        }
}
