package br.app.contacerta.ui.inicio

import br.app.contacerta.data.arquivonuvem.VinculoNuvem
import br.app.contacerta.data.arquivonuvem.VinculoRepository
import br.app.contacerta.di.Agora
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.calc.ModoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.testutil.CadastroRepositoryFake
import br.app.contacerta.testutil.ConfigRepositoryFake
import br.app.contacerta.testutil.ConsultaLancamentosRepositoryFake
import br.app.contacerta.testutil.Dados
import br.app.contacerta.testutil.LancamentoRepositoryFake
import br.app.contacerta.testutil.PreferenciasRepositoryFake
import br.app.contacerta.testutil.ResumoContasRepositoryFake
import br.app.contacerta.testutil.ResumoRepositoryFake
import br.app.contacerta.ui.periodo.ControlePeriodo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Spec 003, US2: saldo, mês atual, regra, últimas transações e situação da nuvem no Início. */
@OptIn(ExperimentalCoroutinesApi::class)
class InicioViewModelTest {
    private val lancamentos = LancamentoRepositoryFake()
    private val cadastros = CadastroRepositoryFake()
    private val consulta = ConsultaLancamentosRepositoryFake(lancamentos)
    private val vinculos =
        object : VinculoRepository {
            val fluxo = MutableStateFlow<VinculoNuvem?>(null)

            override fun observar() = fluxo

            override suspend fun obter() = fluxo.value

            override suspend fun salvar(vinculo: VinculoNuvem) {
                fluxo.value = vinculo
            }

            override suspend fun apagar() {
                fluxo.value = null
            }
        }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val resumos = ResumoRepositoryFake(lancamentos, cadastros)
    private val periodo = ControlePeriodo(PreferenciasRepositoryFake(), resumos, Hoje { LocalDate(2026, 3, 15) })

    private fun TestScope.vm(): InicioViewModel {
        val vm =
            InicioViewModel(
                cadastros,
                resumos,
                ResumoContasRepositoryFake(lancamentos, cadastros),
                consulta,
                ConfigRepositoryFake(),
                vinculos,
                Agora { LocalDateTime(2026, 3, 15, 19, 30) },
                lancamentos,
                periodo,
            )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    private suspend fun lancar(
        id: String,
        data: LocalDate,
        entrada: Long = 0,
        saida: Long = 0,
    ) = lancamentos.salvar(
        Lancamento(
            id,
            data,
            if (entrada > 0) TipoLancamento.ENTRADA else TipoLancamento.SAIDA,
            Dados.nubank.id,
            null,
            id,
            Dados.alimentacao.id,
            null,
            Dados.necessidades.id,
            entrada = Money(entrada),
            saida = Money(saida),
        ),
    )

    @Test
    fun `mostra o saldo de hoje, so o mes atual e as tres ultimas sem datas futuras`() =
        runTest {
            lancar("fevereiro", LocalDate(2026, 2, 10), entrada = 50_000)
            lancar("salario", LocalDate(2026, 3, 1), entrada = 100_000)
            lancar("mercado", LocalDate(2026, 3, 5), saida = 20_000)
            lancar("padaria", LocalDate(2026, 3, 6), saida = 5_000)
            lancar("futuro", LocalDate(2026, 3, 30), saida = 1_000)
            val e = vm().estado.value
            assertFalse(e.carregando)
            assertEquals(Saudacao.BOA_NOITE, e.saudacao)
            assertEquals(Periodo(3, 2026), e.mes)
            assertEquals("Domingo, 15 de março", e.hojePorExtenso)
            assertEquals(Money(125_000), e.saldoTotal)
            assertEquals(Money(100_000), e.receitas)
            assertEquals(Money(26_000), e.despesas)
            assertEquals(Money(26_000), e.regra.faixa(FaixaRegra.NECESSIDADES)?.realizado)
            assertEquals(listOf("padaria", "mercado", "salario"), e.ultimas.map { it.descricao })
        }

    @Test
    fun `outro mes muda receitas, despesas e regra, mas nao o saldo de hoje`() =
        runTest {
            lancar("fevereiro", LocalDate(2026, 2, 10), entrada = 50_000)
            lancar("salario", LocalDate(2026, 3, 1), entrada = 100_000)
            val vm = vm()
            vm.moverMes(-1)
            val e = vm.estado.value
            assertEquals(Periodo(2, 2026), e.mesResumo)
            assertFalse(e.noMesAtual)
            assertEquals(Periodo(3, 2026), e.mes, "o cabeçalho continua no mês de hoje")
            assertEquals(Money(50_000), e.receitas)
            assertEquals(Money(150_000), e.saldoTotal)
            vm.voltarAoMesAtual()
            assertEquals(Periodo(3, 2026), vm.estado.value.mesResumo)
            assertTrue(vm.estado.value.noMesAtual)
        }

    @Test
    fun `o mes do Inicio e o periodo do app sao o mesmo (spec 019, O3)`() =
        runTest {
            val vm = vm()
            vm.moverMes(-1)
            assertEquals(Periodo(2, 2026), periodo.estado.first().periodo, "mudar no Início muda nas outras telas")
            periodo.escolherMes(7)
            assertEquals(Periodo(7, 2026), vm.estado.value.mesResumo, "mudar em outra tela muda no Início")
            periodo.escolherModo(ModoPeriodo.ANO)
            assertEquals(Periodo(3, 2026), vm.estado.value.mesResumo, "fora do modo mês, o Início mostra o mês de hoje")
            vm.levarMes()
            assertEquals(Periodo(3, 2026), periodo.estado.first().periodo, "Ver todas leva o mês que estava na tela")
        }

    @Test
    fun `escolher mes e ano leva a outro ano e todos e ignorado`() =
        runTest {
            val vm = vm()
            vm.escolherAno(2025)
            vm.escolherMes(12)
            assertEquals(Periodo(12, 2025), vm.estado.value.mesResumo)
            vm.escolherMes(0)
            vm.escolherAno(0)
            assertEquals(Periodo(12, 2025), vm.estado.value.mesResumo)
            vm.moverMes(1)
            assertEquals(Periodo(1, 2026), vm.estado.value.mesResumo)
        }

    @Test
    fun `conta arquivada fica fora do saldo total`() =
        runTest {
            cadastros.contas.value =
                listOf(Dados.nubank.copy(saldoInicial = Money(1_000)), Dados.inter.copy(saldoInicial = Money(9_000), arquivada = true))
            val e = vm().estado.value
            assertEquals(Money(1_000), e.saldoTotal)
            assertEquals(1, e.contas)
            assertTrue(e.regra.semReceitas)
        }

    @Test
    fun `nuvem so aparece ligada quando existe um arquivo vinculado`() =
        runTest {
            val vm = vm()
            assertFalse(vm.estado.value.nuvemLigada)
            vinculos.salvar(VinculoNuvem("content://x", "a", "Google Drive", "", "", 1, Long.MAX_VALUE))
            assertTrue(vm.estado.value.nuvemLigada)
            assertFalse(vm.estado.value.avisoNuvem)
            vinculos.salvar(VinculoNuvem("content://x", "a", "Google Drive", "", "", 1, ultimaGravacao = 1))
            assertTrue(vm.estado.value.avisoNuvem, "parada há mais de 7 dias")
        }

    @Test
    fun `falha ao ler mostra erro e tentar de novo recupera`() =
        runTest {
            consulta.falhar = true
            val vm = vm()
            assertTrue(vm.estado.value.erro)
            consulta.falhar = false
            vm.tentarNovamente()
            assertFalse(vm.estado.value.erro)
        }

    @Test
    fun `saudacao acompanha a hora`() {
        assertEquals(Saudacao.BOA_NOITE, Saudacao.da(4))
        assertEquals(Saudacao.BOM_DIA, Saudacao.da(5))
        assertEquals(Saudacao.BOA_TARDE, Saudacao.da(12))
        assertEquals(Saudacao.BOA_NOITE, Saudacao.da(18))
    }
}
