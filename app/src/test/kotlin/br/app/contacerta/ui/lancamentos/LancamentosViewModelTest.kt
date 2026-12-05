package br.app.contacerta.ui.lancamentos

import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import br.app.contacerta.data.repo.FormatoExportacao
import br.app.contacerta.di.Agora
import br.app.contacerta.di.Hoje
import br.app.contacerta.domain.filter.CampoOrdenacao
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.lancamento.ExcluirLancamento
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.testutil.ArquivosFake
import br.app.contacerta.testutil.CadastroRepositoryFake
import br.app.contacerta.testutil.ConsultaLancamentosRepositoryFake
import br.app.contacerta.testutil.Dados
import br.app.contacerta.testutil.ExportacaoRepositoryFake
import br.app.contacerta.testutil.LancamentoRepositoryFake
import br.app.contacerta.testutil.PreferenciasRepositoryFake
import br.app.contacerta.testutil.ResumoRepositoryFake
import br.app.contacerta.ui.contas.NavegacaoLista
import br.app.contacerta.ui.periodo.ControlePeriodo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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

    private val consulta = ConsultaLancamentosRepositoryFake(lancamentos)
    private val cadastros = CadastroRepositoryFake()
    private val exportacao = ExportacaoRepositoryFake(consulta)
    private val arquivos = ArquivosFake()
    private val navegacao = NavegacaoLista()

    private fun TestScope.criarVm(): LancamentosViewModel {
        val periodo = ControlePeriodo(PreferenciasRepositoryFake(), ResumoRepositoryFake(lancamentos, cadastros), Hoje { hoje })
        val vm =
            LancamentosViewModel(
                consulta,
                cadastros,
                ExcluirLancamento(lancamentos),
                Hoje { hoje },
                periodo,
                exportacao,
                arquivos,
                Agora { LocalDateTime(2026, 3, 15, 9, 30) },
                navegacao,
            )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    /**
     * Itens da página atual. `asSnapshot()` espera o fluxo terminar, e os fluxos do ViewModel são infinitos:
     * por isso a foto é tirada só da [PagingData] mais recente.
     */
    private suspend fun <T : Any> Flow<PagingData<T>>.foto(): List<T> = flowOf(first()).asSnapshot()

    private suspend fun LancamentosViewModel.itens() = linhas.foto().filterIsInstance<LinhaLista.Item>().map { it.item }

    private suspend fun LancamentosViewModel.ids() = itens().map { it.id }

    private val nomesContas = mapOf(Dados.nubank.id to "Nubank", Dados.inter.id to "Inter")
    private val nomesCategorias = mapOf(Dados.alimentacao.id to "Alimentação")

    @Test
    fun `transferencia mostra origem e destino nos dois lados, futuro e misto`() {
        val saida =
            LancamentosViewModel.paraItem(
                l("s", ts = 500_00, tid = "t", conta = Dados.inter.id, vinc = Dados.nubank.id, tipo = TipoLancamento.TRANSFERENCIA),
                nomesContas,
                nomesCategorias,
                hoje,
            )
        assertEquals(TipoItem.TRANSFERENCIA, saida.tipo)
        assertEquals("Inter" to "Nubank", saida.transferenciaDePara)
        assertEquals(Money(500_00), saida.valor)
        val entrada =
            LancamentosViewModel.paraItem(
                l("e", te = 500_00, tid = "t", conta = Dados.nubank.id, vinc = Dados.inter.id, tipo = TipoLancamento.TRANSFERENCIA),
                nomesContas,
                nomesCategorias,
                hoje,
            )
        assertEquals("Inter" to "Nubank", entrada.transferenciaDePara)
        assertTrue(
            LancamentosViewModel.paraItem(l("f", data = LocalDate(2026, 3, 25), saida = 1), nomesContas, nomesCategorias, hoje).futuro,
        )
        val r = LancamentosViewModel.paraItem(l("r", entrada = 100_00, tipo = TipoLancamento.ENTRADA), nomesContas, nomesCategorias, hoje)
        assertEquals(TipoItem.ENTRADA, r.tipo)
        assertEquals("Alimentação • Nubank", r.detalhe)
        val m =
            LancamentosViewModel.paraItem(
                l("m", entrada = 5_00, saida = 7_00, tipo = TipoLancamento.MISTO),
                nomesContas,
                nomesCategorias,
                hoje,
            )
        assertEquals(Money(-2_00), m.valor)
    }

    @Test
    fun `par de transferencia aparece uma vez na lista`() =
        runTest {
            lancamentos.salvar(
                l("s", ts = 500_00, tid = "t", conta = Dados.inter.id, vinc = Dados.nubank.id, tipo = TipoLancamento.TRANSFERENCIA),
            )
            lancamentos.salvar(
                l("e", te = 500_00, tid = "t", conta = Dados.nubank.id, vinc = Dados.inter.id, tipo = TipoLancamento.TRANSFERENCIA),
            )
            assertEquals(listOf("s"), criarVm().ids())
        }

    @Test
    fun `cabecalhos por dia so na ordenacao por data (US3-6)`() =
        runTest {
            lancamentos.salvar(l("a", data = LocalDate(2026, 3, 10), saida = 1))
            lancamentos.salvar(l("b", data = LocalDate(2026, 3, 10), saida = 2))
            lancamentos.salvar(l("c", data = LocalDate(2026, 3, 4), saida = 3))
            val vm = criarVm()
            val linhas = vm.linhas.foto()
            assertEquals(2, linhas.count { it is LinhaLista.Cabecalho })
            assertEquals(LinhaLista.Cabecalho(LocalDate(2026, 3, 10)), linhas.first())
            vm.ordenarPor(CampoOrdenacao.SAIDA)
            assertTrue(vm.linhas.foto().none { it is LinhaLista.Cabecalho })
        }

    @Test
    fun `busca e filtros combinados, totais e limpar filtros (US3-1, US3-2, US3-3, US3-5)`() =
        runTest {
            lancamentos.salvar(l("mercado", saida = 100_00).copy(descricao = "Supermercado Pão"))
            lancamentos.salvar(l("salario", entrada = 1_000_00, tipo = TipoLancamento.ENTRADA).copy(descricao = "Salário"))
            lancamentos.salvar(l("inter", saida = 50_00, conta = Dados.inter.id).copy(descricao = "Padaria"))
            val vm = criarVm()
            assertEquals(3, vm.estado.value.totais.quantidade)

            vm.filtrar { it.copy(texto = "PÃO") }
            assertEquals(listOf("mercado"), vm.ids())
            assertEquals(Money(100_00), vm.estado.value.totais.saidas)
            assertTrue(vm.estado.value.filtro.ativo)

            vm.filtrar { it.copy(texto = "", contaId = Dados.nubank.id) }
            assertEquals(setOf("mercado", "salario"), vm.ids().toSet())
            assertEquals(Money(1_000_00), vm.estado.value.totais.entradas)
            assertEquals(Money(900_00), vm.estado.value.totais.saldo)

            vm.filtrar { it.copy(dataFinal = LocalDate(2026, 3, 1)) }
            assertTrue(vm.ids().isEmpty())
            assertEquals(0, vm.estado.value.totais.quantidade)

            vm.limparFiltros()
            assertEquals(FiltroLancamentos.VAZIO, vm.estado.value.filtro)
            assertFalse(vm.estado.value.filtro.ativo)
            assertEquals(3, vm.ids().size)
        }

    @Test
    fun `ordenar pelo mesmo campo inverte o sentido (US3-4)`() =
        runTest {
            lancamentos.salvar(l("a", data = LocalDate(2026, 3, 1), saida = 30_00))
            lancamentos.salvar(l("b", data = LocalDate(2026, 3, 2), saida = 10_00))
            lancamentos.salvar(l("c", data = LocalDate(2026, 3, 3), saida = 20_00))
            val vm = criarVm()
            assertEquals(listOf("c", "b", "a"), vm.ids())
            vm.ordenarPor(CampoOrdenacao.SAIDA)
            assertEquals(Ordenacao(CampoOrdenacao.SAIDA, false), vm.estado.value.ordenacao)
            assertEquals(listOf("a", "c", "b"), vm.ids())
            vm.ordenarPor(CampoOrdenacao.SAIDA)
            assertEquals(listOf("b", "c", "a"), vm.ids())
            vm.ordenarPor(CampoOrdenacao.DATA)
            assertEquals(listOf("c", "b", "a"), vm.ids())
        }

    @Test
    fun `confirmar exclusao emite evento com os excluidos e cancelar nao exclui`() =
        runTest {
            lancamentos.salvar(l("a", saida = 1))
            val vm = criarVm()
            val item = vm.itens().single()
            vm.pedirExclusao(item)
            assertEquals(item, vm.estado.value.confirmandoExclusao)
            vm.confirmarExclusao()
            val evento = vm.eventos.first()
            assertIs<EventoLista.Excluido>(evento)
            assertEquals(listOf("a"), evento.excluidos.map { it.id })
            assertTrue(vm.itens().isEmpty())

            lancamentos.salvar(l("b", saida = 1))
            vm.pedirExclusao(vm.itens().single())
            vm.cancelarExclusao()
            assertEquals(null, vm.estado.value.confirmandoExclusao)
            assertEquals(1, vm.itens().size)
        }

    @Test
    fun `lista respeita o periodo global (US2-6)`() =
        runTest {
            lancamentos.salvar(l("mar", data = LocalDate(2026, 3, 10), saida = 1))
            lancamentos.salvar(l("abr", data = LocalDate(2026, 4, 10), saida = 1))
            val vm = criarVm()
            assertEquals(2, vm.ids().size)
            vm.escolherMes(4)
            assertEquals(listOf("abr"), vm.ids())
            vm.escolherMes(5)
            assertTrue(vm.ids().isEmpty())
            assertTrue(vm.estado.value.temLancamentos)
        }

    @Test
    fun `falha ao ler mostra erro e tentar novamente recupera`() =
        runTest {
            lancamentos.salvar(l("a", saida = 1))
            consulta.falhar = true
            val vm = criarVm()
            assertTrue(vm.estado.value.erro)
            consulta.falhar = false
            vm.tentarNovamente()
            assertFalse(vm.estado.value.erro)
            assertEquals(1, vm.estado.value.totais.quantidade)
        }

    @Test
    fun `exportar usa a lista atual e avisa a quantidade`() =
        runTest {
            lancamentos.salvar(l("mar", data = LocalDate(2026, 3, 10), saida = 1).copy(descricao = "Padaria"))
            lancamentos.salvar(l("abr", data = LocalDate(2026, 4, 10), saida = 1).copy(descricao = "Feira"))
            val vm = criarVm()
            vm.escolherMes(3)
            vm.filtrar { it.copy(texto = "pad") }
            assertEquals("contacerta-lancamentos-20260315-0930.csv", vm.nomeSugerido(FormatoExportacao.CSV))
            vm.exportarPara(FormatoExportacao.CSV, "content://destino")
            assertEquals(EventoLista.Exportado(1), vm.eventos.first())
            assertEquals("Padaria", arquivos.salvos.getValue("content://destino").toString())
            val (formato, filtro, periodo) = exportacao.chamadas.single()
            assertEquals(FormatoExportacao.CSV, formato)
            assertEquals("pad", filtro.texto)
            assertEquals(3, periodo.mes)
        }

    @Test
    fun `compartilhar gera arquivo e pede o compartilhamento, falha vira aviso`() =
        runTest {
            lancamentos.salvar(l("a", saida = 1))
            val vm = criarVm()
            vm.compartilhar(FormatoExportacao.XLSX)
            val evento = assertIs<EventoLista.Compartilhar>(vm.eventos.first())
            assertEquals("content://teste/contacerta-lancamentos-20260315-0930.xlsx", evento.uri)
            assertEquals(FormatoExportacao.XLSX.tipoMime, evento.tipoMime)
            exportacao.falhar = true
            vm.exportarPara(FormatoExportacao.CSV, "content://x")
            assertEquals(EventoLista.FalhaExportacao, vm.eventos.first())
        }

    @Test
    fun `card de conta abre a lista filtrada pela conta (US5-6)`() =
        runTest {
            lancamentos.salvar(l("nu", saida = 1))
            lancamentos.salvar(l("in", saida = 2, conta = Dados.inter.id))
            val vm = criarVm()
            navegacao.filtrarPorConta(Dados.inter.id)
            assertEquals(Dados.inter.id, vm.estado.value.filtro.contaId)
            assertEquals(listOf("in"), vm.ids())
            assertEquals(null, navegacao.contaPendente.value)
        }
}
