package br.app.contacerta.ui.faturas

import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import br.app.contacerta.domain.calc.FaturasDoCartao
import br.app.contacerta.domain.model.Lancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.testutil.Dados
import br.app.contacerta.ui.lancamentos.OPCOES
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Faturas do cartão de crédito (spec 006, US3). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class FaturasScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val cartao = Dados.nubank.copy(tipo = TipoConta.CARTAO_CREDITO, diaFechamento = 5, diaVencimento = 12)

    private fun l(
        id: String,
        data: LocalDate,
        saida: Long = 0,
        pago: Long = 0,
    ) = Lancamento(
        id,
        data,
        if (pago > 0) TipoLancamento.TRANSFERENCIA else TipoLancamento.SAIDA,
        cartao.id,
        descricao = if (pago > 0) "Pagamento" else "Compra $id",
        categoriaId = Dados.alimentacao.id,
        grupoId = Dados.necessidades.id,
        saida = Money(saida),
        transfEntrada = Money(pago),
        ehTransferencia = pago > 0,
    )

    @Test
    fun faturas() {
        val todos =
            listOf(
                l("1", LocalDate(2026, 2, 10), 300_00),
                l("2", LocalDate(2026, 3, 1), 200_00),
                l("3", LocalDate(2026, 3, 10), 84_90),
                l("4", LocalDate(2026, 4, 2), 120_00).copy(parcela = 1, parcelas = 3),
                l("p", LocalDate(2026, 3, 12), pago = 400_00),
            )
        compose.setContent {
            ContaCertaTheme {
                Surface { FaturasConteudo(FaturasUiState(false, cartao, FaturasDoCartao.calcular(cartao, todos, LocalDate(2026, 3, 20)))) }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/faturas.png", roborazziOptions = OPCOES)
    }
}
