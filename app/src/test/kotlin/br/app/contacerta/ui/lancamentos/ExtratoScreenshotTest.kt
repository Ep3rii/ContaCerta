package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.TotaisFiltro
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.components.AcoesPeriodo
import br.app.contacerta.ui.components.CabecalhoPeriodo
import br.app.contacerta.ui.components.LarguraDeLeitura
import br.app.contacerta.ui.components.ResumoDaConta
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Extrato de um banco (spec 007, itens 13 a 16) em celular pequeno, deitado, tablet e com a fonte ampliada. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ExtratoScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val estado =
        ListaUiState(
            carregando = false,
            anos = listOf(2026),
            periodo = Periodo(3, 2026),
            filtro = FiltroLancamentos(contaId = "nubank"),
        )

    private val linhas =
        linhasComCabecalhos(
            listOf(
                ItemLancamento("1", LocalDate(2026, 3, 12), "Salário", "Salário", Money(5_000_00), TipoItem.ENTRADA, false),
                ItemLancamento("2", LocalDate(2026, 3, 10), "Supermercado", "Alimentação", Money(487_30), TipoItem.SAIDA, false),
                ItemLancamento("3", LocalDate(2026, 3, 10), "Aluguel", "Moradia", Money(1_800_00), TipoItem.SAIDA, false),
                ItemLancamento("4", LocalDate(2026, 3, 8), "Farmácia", "Saúde", Money(63_10), TipoItem.SAIDA, false),
            ),
        )

    @Composable
    private fun Extrato(baixa: Boolean) {
        LarguraDeLeitura {
            Column(Modifier.fillMaxSize()) {
                CabecalhoPeriodo("Nubank", estado.periodo, estado.anos, AcoesPeriodo(), onVoltar = {})
                val topo: @Composable () -> Unit = {
                    ResumoDaConta(Money(12_345_67), cartao = false, TotaisFiltro(4, Money(5_000_00), Money(2_350_40)))
                    BarraConsulta(estado, {}, {}, {}, {})
                }
                if (!baixa) topo()
                Box(Modifier.weight(1f)) { ListaParaScreenshot(estado, linhas, if (baixa) topo else null) }
            }
        }
    }

    private fun capturar(
        nome: String,
        baixa: Boolean = false,
        fonte: Float = 1f,
    ) {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, fonte)) {
                ContaCertaTheme { Surface { Extrato(baixa) } }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$nome.png", roborazziOptions = OPCOES)
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun celularPequeno() = capturar("extrato_celular_pequeno")

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun celularDeitado() = capturar("extrato_deitado", baixa = true)

    @Test
    @Config(qualifiers = "w900dp-h1200dp-mdpi")
    fun tablet() = capturar("extrato_tablet")

    @Test
    @Config(qualifiers = "w360dp-h1200dp-xhdpi")
    fun fonteAmpliada() = capturar("extrato_fonte_ampliada", fonte = 1.5f)
}
