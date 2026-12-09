package br.app.contacerta.ui.contas

import androidx.lifecycle.SavedStateHandle
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.regra.GarantirGrupos
import br.app.contacerta.domain.repo.TipoCadastro
import br.app.contacerta.testutil.CadastroRepositoryFake
import br.app.contacerta.testutil.Dados
import br.app.contacerta.testutil.LancamentoRepositoryFake
import br.app.contacerta.testutil.PreferenciasRepositoryFake
import br.app.contacerta.testutil.ResumoContasRepositoryFake
import br.app.contacerta.testutil.ResumoRepositoryFake
import br.app.contacerta.ui.cadastros.CadastrosViewModel
import br.app.contacerta.ui.cadastros.ContaConcluida
import br.app.contacerta.ui.cadastros.ContaEditViewModel
import br.app.contacerta.ui.cadastros.ErroCadastro
import br.app.contacerta.ui.cadastros.ErroConta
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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** T109 — ContasViewModel, ContaEditViewModel e CadastrosViewModel (US5). */
@OptIn(ExperimentalCoroutinesApi::class)
class ContasViewModelTest {
    private val hoje = LocalDate(2026, 3, 15)
    private val lancamentos = LancamentoRepositoryFake()
    private val cadastros = CadastroRepositoryFake()
    private val navegacao = NavegacaoLista()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun l(
        id: String,
        conta: String = Dados.nubank.id,
        data: LocalDate = LocalDate(2026, 3, 10),
        saida: Long = 0,
        entrada: Long = 0,
    ) = Lancamento(
        id,
        data,
        TipoLancamento.SAIDA,
        conta,
        null,
        "x",
        Dados.alimentacao.id,
        null,
        Dados.necessidades.id,
        entrada = Money(entrada),
        saida = Money(saida),
    )

    private fun TestScope.contasVm(): ContasViewModel {
        val periodo = ControlePeriodo(PreferenciasRepositoryFake(), ResumoRepositoryFake(lancamentos, cadastros), Hoje { hoje })
        val vm =
            ContasViewModel(cadastros, ResumoContasRepositoryFake(lancamentos, cadastros), periodo, Hoje { hoje }, navegacao, lancamentos)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    @Test
    fun `cenario do quickstart - carteira com 100 e saida de 30 mostra saldo 70`() =
        runTest {
            cadastros.contas.value =
                listOf(Conta("cart", "Carteira", TipoConta.CARTEIRA, saldoInicial = Money(100_00), cor = 0, icone = "carteira"))
            lancamentos.salvar(l("a", conta = "cart", saida = 30_00))
            lancamentos.salvar(l("futuro", conta = "cart", data = LocalDate(2026, 3, 20), saida = 5_00))
            val vm = contasVm()
            val cart = vm.estado.value.ativas.single()
            assertEquals(Money(70_00), cart.saldo, "data futura fica fora do saldo atual")
            assertEquals(Money(35_00), cart.resumo.saidas, "mas entra no período")
            assertEquals(Money(35_00), vm.estado.value.consolidado.saidas)
            assertEquals(Money(70_00), vm.estado.value.saldoTotal)
        }

    @Test
    fun `arquivadas ficam separadas e o card abre a lista filtrada`() =
        runTest {
            cadastros.contas.value = listOf(Dados.nubank, Dados.inter.copy(arquivada = true))
            val vm = contasVm()
            assertEquals(listOf(Dados.nubank.id), vm.estado.value.ativas.map { it.conta.id })
            assertEquals(listOf(Dados.inter.id), vm.estado.value.arquivadas.map { it.conta.id })
            vm.abrirLancamentosDa(Dados.inter.id)
            assertEquals(Dados.inter.id, navegacao.contaPendente.value)
        }

    @Test
    fun `reordenar grava as ativas na ordem escolhida e as arquivadas no fim`() =
        runTest {
            val carteira = Conta("cart", "Carteira", TipoConta.CARTEIRA, cor = 0, icone = "carteira")
            cadastros.contas.value = listOf(Dados.inter.copy(arquivada = true), Dados.nubank, carteira)
            val vm = contasVm()
            vm.reordenar(listOf("cart", Dados.nubank.id))
            assertEquals(listOf("cart", Dados.nubank.id, Dados.inter.id), cadastros.contas.value.map { it.id })
        }

    @Test
    fun `nova conta valida nome e saldo e grava com saldo negativo`() =
        runTest {
            val vm = ContaEditViewModel(cadastros, SavedStateHandle())
            vm.salvar()
            assertTrue(ErroConta.NOME_OBRIGATORIO in vm.estado.value.erros)
            vm.alterar { it.copy(nome = "nubank", saldoTexto = "-12,50") }
            vm.salvar()
            assertEquals(setOf(ErroConta.NOME_DUPLICADO), vm.estado.value.erros)
            vm.alterar { it.copy(nome = "Carteira", saldoTexto = "abc") }
            vm.salvar()
            assertEquals(setOf(ErroConta.SALDO_INVALIDO), vm.estado.value.erros)
            vm.escolherTipo(TipoConta.CARTEIRA)
            assertEquals("carteira", vm.estado.value.icone)
            vm.alterar { it.copy(saldoTexto = "-12,50") }
            vm.salvar()
            assertEquals(ContaConcluida, vm.concluido.first())
            val nova = cadastros.contas.value.single { it.nome == "Carteira" }
            assertEquals(Money(-12_50), nova.saldoInicial)
            assertEquals(TipoConta.CARTEIRA, nova.tipo)
        }

    @Test
    fun `excluir conta em uso pede destino ou arquiva`() =
        runTest {
            cadastros.usos[TipoCadastro.CONTA to Dados.inter.id] = 3
            val vm = ContaEditViewModel(cadastros, SavedStateHandle(mapOf(ContaEditViewModel.ARG_ID to Dados.inter.id)))
            assertEquals("Inter", vm.estado.value.nome)
            vm.pedirExclusao()
            val pedido = assertNotNull(vm.estado.value.excluindo)
            assertEquals(3, pedido.usos)
            assertEquals(listOf(Dados.nubank.id), pedido.destinos.map { it.first })
            vm.excluir(Dados.nubank.id)
            vm.concluido.first()
            assertEquals(Triple(TipoCadastro.CONTA, Dados.inter.id, Dados.nubank.id), cadastros.exclusoes.single())

            val outra = ContaEditViewModel(cadastros, SavedStateHandle(mapOf(ContaEditViewModel.ARG_ID to Dados.nubank.id)))
            outra.pedirExclusao()
            outra.arquivar()
            outra.concluido.first()
            assertTrue(cadastros.contas.value.single { it.id == Dados.nubank.id }.arquivada)
        }

    @Test
    fun `categorias - criar com grupo padrao, duplicado, subcategoria e excluir com destino`() =
        runTest {
            val vm = CadastrosViewModel(cadastros, GarantirGrupos(cadastros))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            vm.novaCategoria(TipoCategoria.DESPESA)
            vm.alterarCategoria { it.copy(nome = "Pets", tipo = TipoCategoria.DESPESA, grupoPadraoId = Dados.desejos.id) }
            vm.salvarCategoria()
            val pets = vm.estado.value.categorias.single { it.nome == "Pets" }
            assertEquals(Dados.desejos.id, pets.grupoPadraoId)
            assertEquals(null, vm.estado.value.categoria)

            vm.novaCategoria(TipoCategoria.DESPESA)
            vm.alterarCategoria { it.copy(nome = "pets") }
            vm.salvarCategoria()
            assertEquals(ErroCadastro.NOME_DUPLICADO, vm.estado.value.categoria?.erro)
            vm.fecharFormularios()

            vm.novaSubcategoria(pets.id)
            vm.alterarSubcategoria { it.copy(nome = "Ração") }
            vm.salvarSubcategoria()
            assertEquals(listOf("Ração"), vm.estado.value.subcategoriasPorCategoria[pets.id]?.map { it.nome })

            cadastros.usos[TipoCadastro.CATEGORIA to pets.id] = 2
            vm.pedirExclusao(TipoCadastro.CATEGORIA, pets.id)
            val ex = assertNotNull(vm.estado.value.excluindo)
            assertEquals(2, ex.pedido.usos)
            assertTrue(pets.id !in ex.pedido.destinos.map { it.first })
            vm.excluir(Dados.alimentacao.id)
            assertEquals(Triple(TipoCadastro.CATEGORIA, pets.id, Dados.alimentacao.id), cadastros.exclusoes.last())
            assertEquals(null, vm.estado.value.excluindo)
        }

    @Test
    fun `categorias - as quatro faixas da regra existem, e arquivar no lugar de excluir`() =
        runTest {
            val vm = CadastrosViewModel(cadastros, GarantirGrupos(cadastros))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
            assertEquals(FaixaRegra.entries.toSet(), vm.estado.value.grupos.map { it.faixa }.toSet())
            assertEquals(FaixaRegra.DESEJOS, vm.estado.value.faixa(Dados.lazer.grupoPadraoId))
            cadastros.usos[TipoCadastro.CATEGORIA to Dados.lazer.id] = 1
            vm.pedirExclusao(TipoCadastro.CATEGORIA, Dados.lazer.id)
            vm.arquivar()
            assertTrue(vm.estado.value.categorias.single { it.id == Dados.lazer.id }.arquivada)
            vm.editarCategoria(Categoria("x", "", TipoCategoria.AMBOS))
            vm.salvarCategoria()
            assertEquals(ErroCadastro.NOME_OBRIGATORIO, vm.estado.value.categoria?.erro)
        }
}
