package br.app.contacerta.ui.lancamentos

import androidx.lifecycle.SavedStateHandle
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.lancamento.CarregarFormulario
import br.app.contacerta.domain.lancamento.ErroCampo
import br.app.contacerta.domain.lancamento.EscopoParcela
import br.app.contacerta.domain.lancamento.GerarRepeticoes
import br.app.contacerta.domain.lancamento.SalvarLancamento
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoCategoria
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.domain.regra.GarantirGrupos
import br.app.contacerta.testutil.CadastroRepositoryFake
import br.app.contacerta.testutil.Dados
import br.app.contacerta.testutil.LancamentoRepositoryFake
import br.app.contacerta.ui.navigation.RotaFormulario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** T041 — estados, erros por campo, filtro de categorias, sugestão, duplicar e falha de gravação. */
@OptIn(ExperimentalCoroutinesApi::class)
class LancamentoFormViewModelTest {
    private val hoje = LocalDate(2026, 12, 4)
    private lateinit var cadastros: CadastroRepositoryFake
    private lateinit var lancamentos: LancamentoRepositoryFake

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        cadastros = CadastroRepositoryFake()
        lancamentos = LancamentoRepositoryFake()
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(args: Map<String, String> = emptyMap()) =
        LancamentoFormViewModel(
            SavedStateHandle(args),
            cadastros,
            lancamentos,
            SalvarLancamento(lancamentos),
            CarregarFormulario(lancamentos),
            GerarRepeticoes(lancamentos),
            GarantirGrupos(cadastros),
            Hoje { hoje },
        )

    @Test
    fun `novo lancamento comeca como saida, hoje, primeira conta e so categorias de despesa`() {
        val s = vm().estado.value
        assertFalse(s.carregando)
        assertEquals(TipoLancamento.SAIDA, s.form.tipo)
        assertEquals(hoje, s.form.data)
        assertEquals(Dados.nubank.id, s.form.contaId)
        assertEquals(listOf("Alimentação", "Lazer e Bem-estar"), s.categorias.map { it.nome })
    }

    @Test
    fun `acao rapida do Inicio abre no tipo escolhido, e a transferencia ja tem categoria`() {
        val entrada = vm(mapOf(RotaFormulario.ARG_TIPO to "ENTRADA")).estado.value
        assertEquals(TipoLancamento.ENTRADA, entrada.form.tipo)
        assertEquals(listOf("Receitas"), entrada.categorias.map { it.nome })
        val transferencia = vm(mapOf(RotaFormulario.ARG_TIPO to "TRANSFERENCIA")).estado.value
        assertEquals(TipoLancamento.TRANSFERENCIA, transferencia.form.tipo)
        assertEquals(Dados.transfSaida.id, transferencia.form.categoriaId)
    }

    @Test
    fun `salvar vazio mostra erros no proprio campo (FR-002)`() {
        val vm = vm()
        vm.salvar()
        val erros = vm.estado.value.erros
        assertEquals(ErroCampo.OBRIGATORIO, erros[CampoLancamento.DESCRICAO])
        assertEquals(ErroCampo.OBRIGATORIO, erros[CampoLancamento.VALOR])
        assertEquals(ErroCampo.OBRIGATORIO, erros[CampoLancamento.CATEGORIA])
        assertTrue(lancamentos.ativos.value.isEmpty())
        vm.onDescricao("Mercado")
        assertNull(vm.estado.value.erros[CampoLancamento.DESCRICAO])
    }

    @Test
    fun `repetir cria os meses passados e os 12 seguintes, e recusa data com mais de um ano (spec 003, 021)`() =
        runTest {
            val vm = vm()
            vm.onDescricao("Aluguel")
            vm.onCategoria(Dados.alimentacao.id)
            vm.onValor("10")
            vm.onRepetir(true)
            vm.onData(hoje.minus(13, DateTimeUnit.MONTH))
            vm.salvar()
            assertEquals(ErroCampo.REPETICAO_ANTIGA, vm.estado.value.erros[CampoLancamento.DATA])
            assertTrue(lancamentos.ativos.value.isEmpty())
            vm.onData(hoje.minus(2, DateTimeUnit.MONTH))
            vm.salvar()
            assertEquals(15, lancamentos.ativos.value.size)
            assertEquals(hoje.plus(12, DateTimeUnit.MONTH), lancamentos.obterRepetindo().single().data)
            assertEquals(1, lancamentos.ativos.value.values.map { it.serieId }.toSet().size)
        }

    @Test
    fun `editar um mes da serie pergunta o alcance, e desligar com os proximos encerra (spec 021)`() =
        runTest {
            val vm = vm()
            vm.onDescricao("Aluguel")
            vm.onCategoria(Dados.alimentacao.id)
            vm.onValor("10")
            vm.onRepetir(true)
            vm.salvar()
            val primeiro = lancamentos.ativos.value.values.minBy { it.data }
            val edicao = vm(mapOf(RotaFormulario.ARG_ID to primeiro.id))
            assertTrue(edicao.estado.value.form.emSerie)
            edicao.onValor("20")
            edicao.salvar()
            assertTrue(edicao.estado.value.perguntandoEscopo)
            edicao.salvarParcelas(EscopoParcela.PROXIMAS)
            assertTrue(lancamentos.ativos.value.values.all { it.saida == Money(20_00) })
            assertEquals(1, lancamentos.obterRepetindo().size, "a marca continua só no último mês")
            edicao.onRepetir(false)
            edicao.salvar()
            edicao.salvarParcelas(EscopoParcela.PROXIMAS)
            assertTrue(lancamentos.obterRepetindo().isEmpty())
            assertEquals(listOf(primeiro.id), lancamentos.ativos.value.keys.toList())
        }

    @Test
    fun `escolher categoria pre-seleciona o grupo padrao e salvar emite evento`() =
        runTest {
            val vm = vm()
            vm.onDescricao("Supermercado")
            vm.onCategoria(Dados.alimentacao.id)
            assertEquals(Dados.necessidades.id, vm.estado.value.form.grupoId)
            assertEquals(listOf(Dados.mercado), vm.estado.value.subcategorias)
            vm.onSubcategoria(Dados.mercado.id)
            vm.onValor("487,30")
            vm.salvar()
            val salvo = vm.eventos.first() as EventoForm.Salvo
            val gravado = lancamentos.ativos.value.values.single()
            assertEquals(Money(48_730), gravado.saida)
            // Lançamento novo e simples: o aviso pode oferecer "Desfazer" (spec 019, O5).
            assertEquals(gravado.id, salvo.desfazer)
        }

    @Test
    fun `categoria sem regra nao herda a da anterior, e a escolha da pessoa fica (spec 005)`() =
        runTest {
            val cartao = Categoria("c-car", "Cartão de Crédito", TipoCategoria.DESPESA)
            cadastros.categorias.value += cartao
            val vm = vm()
            vm.onCategoria(Dados.alimentacao.id)
            vm.onCategoria(cartao.id)
            assertNull(vm.estado.value.faixa)
            vm.salvar()
            assertEquals(ErroCampo.OBRIGATORIO, vm.estado.value.erros[CampoLancamento.GRUPO])
            vm.onFaixa(FaixaRegra.NENHUMA)
            assertNull(vm.estado.value.erros[CampoLancamento.GRUPO])
            vm.onCategoria(cartao.id)
            assertEquals(FaixaRegra.NENHUMA, vm.estado.value.faixa)
            assertEquals("Fora da regra", cadastros.grupos.value.single { it.id == vm.estado.value.form.grupoId }.nome)
        }

    @Test
    fun `trocar para entrada limpa categoria incompativel e mostra so receitas`() {
        val vm = vm()
        vm.onCategoria(Dados.alimentacao.id)
        vm.onTipo(TipoLancamento.ENTRADA)
        assertNull(vm.estado.value.form.categoriaId)
        assertEquals(listOf("Receitas"), vm.estado.value.categorias.map { it.nome })
    }

    @Test
    fun `transferencia pre-seleciona TRANSF SAIDA e grupo Transferencia`() {
        val vm = vm()
        vm.onTipo(TipoLancamento.TRANSFERENCIA)
        val f = vm.estado.value.form
        assertEquals(Dados.transfSaida.id, f.categoriaId)
        assertEquals(Dados.transferencia.id, f.grupoId)
    }

    @Test
    fun `sugere categoria pelo historico (FR-004)`() =
        runTest(dispatcher) {
            val primeiro = vm()
            primeiro.onDescricao("Cinema Shopping")
            primeiro.onCategoria(Dados.lazer.id)
            primeiro.onValor("50")
            primeiro.salvar()
            val vm = vm()
            vm.onDescricao("cinema shopping")
            advanceUntilIdle()
            assertEquals(Dados.lazer.id, vm.estado.value.form.categoriaId)
            assertEquals(Dados.desejos.id, vm.estado.value.form.grupoId)
            assertTrue(vm.estado.value.sugestaoAplicada)
        }

    @Test
    fun `sugestao nao sobrescreve categoria escolhida durante a espera (C5)`() =
        runTest(dispatcher) {
            val primeiro = vm()
            primeiro.onDescricao("Cinema Shopping")
            primeiro.onCategoria(Dados.lazer.id)
            primeiro.onValor("50")
            primeiro.salvar()
            val vm = vm()
            vm.onDescricao("cinema shopping")
            vm.onCategoria(Dados.alimentacao.id)
            advanceUntilIdle()
            assertEquals(Dados.alimentacao.id, vm.estado.value.form.categoriaId)
            assertFalse(vm.estado.value.sugestaoAplicada)
        }

    @Test
    fun `falha de gravacao mantem o que foi digitado`() {
        lancamentos.falhar = true
        val vm = vm()
        vm.onDescricao("Farmácia")
        vm.onCategoria(Dados.alimentacao.id)
        vm.onValor("30")
        vm.salvar()
        val s = vm.estado.value
        assertTrue(s.falhaGravacao)
        assertEquals("Farmácia", s.form.descricao)
        assertEquals("30", s.form.valorTexto)
        vm.onValor("31")
        assertFalse(vm.estado.value.falhaGravacao)
    }

    @Test
    fun `duplicar abre com os mesmos dados e a data de hoje (US1-6)`() =
        runTest {
            val original = vm()
            original.onDescricao("Aluguel")
            original.onCategoria(Dados.alimentacao.id)
            original.onValor("1.500,00")
            original.onData(LocalDate(2026, 1, 5))
            original.salvar()
            val id = lancamentos.ativos.value.keys.single()
            val dup = vm(mapOf(RotaFormulario.ARG_DUPLICAR to id)).estado.value
            assertFalse(dup.editando)
            assertEquals("Aluguel", dup.form.descricao)
            assertEquals("1500,00", dup.form.valorTexto)
            assertEquals(hoje, dup.form.data)
            val edit = vm(mapOf(RotaFormulario.ARG_ID to id)).estado.value
            assertTrue(edit.editando)
            assertEquals(LocalDate(2026, 1, 5), edit.form.data)
        }

    @Test
    fun `lancamento inexistente fica indisponivel`() {
        assertEquals(Indisponivel.NAO_ENCONTRADO, vm(mapOf(RotaFormulario.ARG_ID to "x")).estado.value.indisponivel)
    }
}
