package br.app.contacerta.ui.onboarding

import br.app.contacerta.domain.seed.ListaSugerida
import br.app.contacerta.testutil.CadastroRepositoryFake
import br.app.contacerta.testutil.PreferenciasRepositoryFake
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Primeira abertura com a escolha dos bancos (spec 016). */
@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    private val cadastros = CadastroRepositoryFake()
    private val prefs = PreferenciasRepositoryFake().apply { estado.value = estado.value.copy(primeiraAberturaConcluida = false) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm() = OnboardingViewModel(cadastros, prefs)

    @Test
    fun `lista sugerida pede os bancos antes de gravar`() =
        runTest {
            val vm = vm()
            vm.usarListaSugerida()
            assertEquals(emptySet(), vm.bancos.value)
            assertNull(cadastros.bancosDaLista, "nada gravado antes de escolher os bancos")
            vm.alternarBanco("Inter")
            vm.alternarBanco("Nubank")
            vm.alternarBanco("Inter")
            assertEquals(setOf("Nubank"), vm.bancos.value)
            vm.confirmarBancos()
            assertEquals(setOf("Nubank"), cadastros.bancosDaLista)
            assertTrue(prefs.estado.value.primeiraAberturaConcluida)
            assertNull(vm.bancos.value, "apagando os dados depois, a primeira abertura recomeça do início")
        }

    @Test
    fun `marcar todos, desmarcar todos e voltar ao inicio`() =
        runTest {
            val vm = vm()
            vm.usarListaSugerida()
            vm.marcarTodos()
            assertEquals(ListaSugerida.opcoesDeConta.map { it.first }.toSet(), vm.bancos.value)
            vm.marcarTodos()
            assertEquals(emptySet(), vm.bancos.value, "com todos marcados, o mesmo botão desmarca")
            vm.voltarAoInicio()
            assertNull(vm.bancos.value)
            assertFalse(prefs.estado.value.primeiraAberturaConcluida)
        }

    @Test
    fun `sem nenhum banco a lista entra sem contas`() =
        runTest {
            val vm = vm()
            vm.usarListaSugerida()
            vm.confirmarBancos()
            assertEquals(emptySet(), cadastros.bancosDaLista)
        }
}
