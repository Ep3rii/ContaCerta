package br.app.contacerta.ui.categorias

import androidx.lifecycle.SavedStateHandle
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.Alerta
import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.testutil.CadastroRepositoryFake
import br.app.contacerta.testutil.ConfigRepositoryFake
import br.app.contacerta.testutil.Dados
import br.app.contacerta.testutil.LancamentoRepositoryFake
import br.app.contacerta.testutil.PreferenciasRepositoryFake
import br.app.contacerta.testutil.ResumoRepositoryFake
import br.app.contacerta.ui.mais.MetasViewModel
import br.app.contacerta.ui.periodo.ControlePeriodo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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

/** CategoriasViewModel, DetalheCategoriaViewModel e MetasViewModel (US6). */
@OptIn(ExperimentalCoroutinesApi::class)
class CategoriasViewModelTest {
    private val hoje = LocalDate(2026, 3, 15)
    private val lancamentos = LancamentoRepositoryFake()
    private val cadastros = CadastroRepositoryFake()
    private val config = ConfigRepositoryFake()
    private val futuro = Grupo("fut", "Futuro financeiro", FaixaRegra.FUTURO)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun l(
        id: String,
        grupo: String = Dados.necessidades.id,
        saida: Long = 0,
        entrada: Long = 0,
        categoria: String = Dados.alimentacao.id,
        sub: String? = null,
    ) = Lancamento(
        id,
        LocalDate(2026, 3, 10),
        TipoLancamento.SAIDA,
        Dados.nubank.id,
        null,
        "x",
        categoria,
        sub,
        grupo,
        entrada = Money(entrada),
        saida = Money(saida),
    )

    private fun periodo() = ControlePeriodo(PreferenciasRepositoryFake(), ResumoRepositoryFake(lancamentos, cadastros), Hoje { hoje })

    private fun TestScope.vm(): CategoriasViewModel {
        val vm = CategoriasViewModel(ResumoRepositoryFake(lancamentos, cadastros), cadastros, config, periodo())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    private suspend fun cenarioQuickstart() {
        cadastros.grupos.value = cadastros.grupos.value + futuro
        lancamentos.salvar(l("r", entrada = 10_000_00, categoria = Dados.receitas.id))
        lancamentos.salvar(l("n", saida = 6_000_00, sub = Dados.mercado.id))
        lancamentos.salvar(l("d", grupo = Dados.desejos.id, saida = 2_000_00, categoria = Dados.lazer.id))
        lancamentos.salvar(l("f", grupo = futuro.id, saida = 1_000_00, categoria = Dados.lazer.id))
    }

    @Test
    fun `cenario do quickstart com faixas, alertas e despesas por categoria`() =
        runTest {
            cenarioQuickstart()
            val e = vm().estado.value
            assertEquals(Money(6_000_00), e.regra.faixa(FaixaRegra.NECESSIDADES)!!.realizado)
            assertFalse(e.regra.faixa(FaixaRegra.NECESSIDADES)!!.dentroDaMeta)
            assertTrue(e.regra.faixa(FaixaRegra.DESEJOS)!!.dentroDaMeta)
            assertFalse(e.regra.faixa(FaixaRegra.FUTURO)!!.dentroDaMeta)
            assertEquals(
                listOf(Alerta.Sobrou::class, Alerta.MaiorCategoria::class, Alerta.FuturoAbaixo::class, Alerta.NecessidadesAcima::class),
                e.alertas.map { it::class },
            )
            assertEquals(Money(9_000_00), e.totalDespesas)
        }

    @Test
    fun `metas novas mudam o calculo (US6-5)`() =
        runTest {
            cenarioQuickstart()
            val vm = vm()
            config.salvar(ConfigUsuario(60, 20, 20))
            assertTrue(vm.estado.value.regra.faixa(FaixaRegra.NECESSIDADES)!!.dentroDaMeta)
            assertFalse(vm.estado.value.alertas.any { it is Alerta.NecessidadesAcima })
        }

    @Test
    fun `sem receitas a regra nao e calculada`() =
        runTest {
            lancamentos.salvar(l("n", saida = 100_00))
            val e = vm().estado.value
            assertTrue(e.regra.semReceitas)
            assertEquals(Alerta.GastouAMais(Money(100_00)), e.alertas.first())
        }

    @Test
    fun `detalhe da categoria por subcategoria`() =
        runTest {
            lancamentos.salvar(l("a", saida = 300_00, sub = Dados.mercado.id))
            lancamentos.salvar(l("b", saida = 100_00))
            val vm =
                DetalheCategoriaViewModel(
                    ResumoRepositoryFake(lancamentos, cadastros),
                    cadastros,
                    periodo(),
                    SavedStateHandle(
                        mapOf(
                            DetalheCategoriaViewModel.ARG_ID to Dados.alimentacao.id,
                        ),
                    ),
                )
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            val e = vm.estado.value
            assertEquals("Alimentação", e.nome)
            assertEquals(listOf("Mercado", "Sem subcategoria"), e.itens.map { it.nome })
            assertEquals(Money(400_00), e.total)
        }

    @Test
    fun `metas so salvam quando somam 100`() =
        runTest {
            val vm = MetasViewModel(config)
            assertEquals("50", vm.estado.value.necessidades)
            vm.alterar(FaixaRegra.NECESSIDADES, "60")
            assertFalse(vm.estado.value.valido)
            assertEquals(110, vm.estado.value.soma)
            vm.salvar()
            assertEquals(ConfigUsuario(), config.config.value)
            vm.alterar(FaixaRegra.DESEJOS, "2a0")
            assertTrue(vm.estado.value.valido)
            vm.salvar()
            vm.salvo.first()
            assertEquals(ConfigUsuario(60, 20, 20), config.config.value)
            vm.restaurarPadrao()
            assertEquals("30", vm.estado.value.desejos)
        }

    @Test
    fun `nomes das faixas sao salvos e vazio volta ao padrao`() =
        runTest {
            config.config.value = ConfigUsuario(nomeDesejos = "Lazer")
            val vm = MetasViewModel(config)
            assertEquals("Lazer", vm.estado.value.nomes[FaixaRegra.DESEJOS])
            vm.renomear(FaixaRegra.NECESSIDADES, "  Essenciais ")
            vm.renomear(FaixaRegra.DESEJOS, "")
            vm.salvar()
            vm.salvo.first()
            assertEquals(ConfigUsuario(nomeNecessidades = "Essenciais"), config.config.value)
            vm.restaurarPadrao()
            assertTrue(vm.estado.value.nomes.isEmpty())
        }
}
