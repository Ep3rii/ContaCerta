package br.app.contacerta.ui.importar

import br.app.contacerta.data.files.LeitorPlanilha
import br.app.contacerta.data.files.lerPlanilha
import br.app.contacerta.data.repo.ImportacaoRepository
import br.app.contacerta.domain.importacao.EstadoAtual
import br.app.contacerta.domain.importacao.ImportacaoRegistrada
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.importacao.PlanoImportacao
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.repo.FalhaDeGravacaoException
import br.app.contacerta.testutil.ArquivosFake
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** ImportarViewModel: escolha de modo, resumo, confirmação de "substituir", erros, cancelar e desfazer (US4). */
@OptIn(ExperimentalCoroutinesApi::class)
class ImportarViewModelTest {
    private val arquivos = ArquivosFake()
    private val repo = RepoFake()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val csv = "Data;Descrição;Saída\r\n10/03/2026;Mercado;10\r\n11/03/2026;Padaria;5\r\n;Sem data;1\r\n"

    private fun vm(): ImportarViewModel {
        arquivos.documentos["content://planilha"] = "planilha.csv" to csv.toByteArray()
        arquivos.documentos["content://ruim"] = "ruim.xlsx" to "não é zip".toByteArray()
        arquivos.documentos["content://sem-abas"] = "nomes.csv" to "Nome;Valor\r\nA;1\r\n".toByteArray()
        return ImportarViewModel(repo, arquivos)
    }

    private fun kotlinx.coroutines.test.TestScope.coletar(vm: ImportarViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
    }

    @Test
    fun `sem lancamentos vai direto ao resumo e importa`() =
        runTest {
            val vm = vm().also { coletar(it) }
            vm.escolher("content://planilha")
            val resumo = assertIs<EtapaImportacao.Resumo>(vm.estado.value.etapa)
            assertEquals(2, resumo.plano.resumo.importados)
            assertEquals(1, resumo.plano.resumo.semData)
            assertEquals(ModoImportacao.ACRESCENTAR, resumo.plano.modo)
            vm.importar()
            assertEquals(EtapaImportacao.Concluida(2), vm.estado.value.etapa)
            assertEquals(1, repo.aplicados.size)
            assertEquals(1, arquivos.descartados)
        }

    @Test
    fun `com lancamentos pergunta o modo e substituir pede confirmacao`() =
        runTest {
            repo.temLancamentos = true
            val vm = vm().also { coletar(it) }
            vm.escolher("content://planilha")
            assertEquals(EtapaImportacao.EscolhendoModo("planilha.csv"), vm.estado.value.etapa)
            vm.escolherModo(ModoImportacao.SUBSTITUIR)
            vm.importar()
            assertTrue(assertIs<EtapaImportacao.Resumo>(vm.estado.value.etapa).confirmandoSubstituir)
            assertTrue(repo.aplicados.isEmpty())
            vm.voltarDaConfirmacao()
            assertTrue(!assertIs<EtapaImportacao.Resumo>(vm.estado.value.etapa).confirmandoSubstituir)
            vm.importar()
            vm.importar()
            assertEquals(ModoImportacao.SUBSTITUIR, repo.aplicados.single().modo)
        }

    @Test
    fun `arquivo ilegivel, sem abas e falha de gravacao viram erro sem gravar`() =
        runTest {
            val vm = vm().also { coletar(it) }
            vm.escolher("content://ruim")
            assertEquals(EtapaImportacao.Erro(ErroImportacao.FORMATO), vm.estado.value.etapa)
            vm.escolher("content://sem-abas")
            assertEquals(EtapaImportacao.Erro(ErroImportacao.SEM_ABAS), vm.estado.value.etapa)
            vm.escolher("content://nao-existe")
            assertEquals(EtapaImportacao.Erro(ErroImportacao.FORMATO), vm.estado.value.etapa)
            vm.escolher("content://planilha")
            repo.falharAoGravar = true
            vm.importar()
            assertEquals(EtapaImportacao.Erro(ErroImportacao.GRAVACAO), vm.estado.value.etapa)
            assertTrue(repo.aplicados.isEmpty())
            vm.recomecar()
            assertEquals(EtapaImportacao.Inicio, vm.estado.value.etapa)
        }

    @Test
    fun `cancelar durante a leitura volta ao inicio sem gravar`() =
        runTest {
            val vm = vm().also { coletar(it) }
            repo.pausa = CompletableDeferred()
            vm.escolher("content://planilha")
            assertIs<EtapaImportacao.Lendo>(vm.estado.value.etapa)
            vm.cancelar()
            assertEquals(EtapaImportacao.Inicio, vm.estado.value.etapa)
            assertTrue(repo.aplicados.isEmpty())
        }

    @Test
    fun `desfazer a ultima importacao com confirmacao`() =
        runTest {
            val vm = vm().also { coletar(it) }
            assertNull(vm.estado.value.desfazivel)
            repo.ultima.value = ImportacaoRegistrada("imp", "planilha.csv", 0, ModoImportacao.ACRESCENTAR, 2, false)
            assertEquals("imp", vm.estado.value.desfazivel?.id)
            vm.pedirDesfazer()
            assertTrue(vm.estado.value.confirmandoDesfazer)
            vm.confirmarDesfazer()
            assertEquals(listOf("imp"), repo.desfeitos)
            assertEquals(AvisoImportacao.DESFEITA, vm.estado.value.aviso)
            assertNull(vm.estado.value.desfazivel)
            vm.avisoMostrado()
            assertNull(vm.estado.value.aviso)
            repo.ultima.value = ImportacaoRegistrada("sub", "planilha.csv", 0, ModoImportacao.SUBSTITUIR, 2, false)
            assertNull(vm.estado.value.desfazivel, "substituir não pode ser desfeita")
        }

    /** Repositório em memória que usa os leitores reais (CSV) e o plano do domínio. */
    private class RepoFake : ImportacaoRepository {
        var temLancamentos = false
        var falharAoGravar = false
        var pausa: CompletableDeferred<Unit>? = null
        val aplicados = mutableListOf<PlanoImportacao>()
        val desfeitos = mutableListOf<Id>()
        val ultima = MutableStateFlow<ImportacaoRegistrada?>(null)

        override suspend fun temLancamentos() = temLancamentos

        override suspend fun analisar(
            arquivo: File,
            nomeArquivo: String,
            modo: ModoImportacao,
            aoProgredir: (Int) -> Unit,
        ): PlanoImportacao {
            pausa?.await()
            val leitura = LeitorPlanilha.abrir(arquivo, nomeArquivo).use { lerPlanilha(it, aoProgredir) }
            var n = 0
            return leitura.montar(nomeArquivo, modo, EstadoAtual(emptyList(), emptyList(), emptyList(), emptyList(), emptySet()), "imp") {
                "id${n++}"
            }
        }

        override suspend fun aplicar(plano: PlanoImportacao) {
            if (falharAoGravar) throw FalhaDeGravacaoException(RuntimeException("disco cheio"))
            aplicados += plano
        }

        override fun observarUltima() = ultima

        override suspend fun desfazer(id: Id): Boolean {
            desfeitos += id
            ultima.value = ultima.value?.copy(desfeita = true)
            return true
        }
    }
}
