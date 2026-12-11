package br.app.contacerta.ui.visaogeral

import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResultadoFaixa
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.relatorio.CompromissoDoMes
import br.app.contacerta.domain.relatorio.MaiorGasto
import br.app.contacerta.domain.relatorio.RelatorioDoPeriodo
import br.app.contacerta.domain.relatorio.Variacao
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

/** Aba Relatórios com todos os blocos da spec 014, numa tela alta para caber tudo. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h3600dp-xxhdpi")
class RelatorioCompletoScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val relatorio =
        RelatorioDoPeriodo(
            receitas = Variacao(Money(1_015_000), Money(892_000)),
            despesas = Variacao(Money(790_907), Money(467_449)),
            saldo = Variacao(Money(224_093), Money(424_551)),
            receitasPorCategoria = listOf(TotalCategoria("s", "Salário", Money(850_000)), TotalCategoria("f", "Freelas", Money(165_000))),
            despesasPorConta =
                listOf(
                    TotalCategoria("c", "Cartão Nubank", Money(420_000)),
                    TotalCategoria("i", "Inter", Money(280_907)),
                    TotalCategoria("d", "Dinheiro", Money(90_000)),
                ),
            maioresGastos =
                listOf(
                    MaiorGasto(LocalDate(2026, 3, 5), "Aluguel", "Moradia", "Inter", Money(210_000)),
                    MaiorGasto(LocalDate(2026, 3, 18), "Notebook 1/6", "Lazer e Bem-estar", "Cartão Nubank", Money(120_000)),
                    MaiorGasto(LocalDate(2026, 3, 9), "Reserva", "Poupança e Investimentos", "Inter", Money(100_000)),
                    MaiorGasto(LocalDate(2026, 3, 10), "Financiamento", "Dívidas e Ônus Reais", "Inter", Money(95_000)),
                    MaiorGasto(LocalDate(2026, 3, 12), "Combustível", "Transporte", "Cartão Nubank", Money(68_215)),
                ),
            mediaPorDia = Money(25_513),
            mediaPorGasto = Money(37_662),
            compromissos =
                listOf(
                    CompromissoDoMes(Periodo(4, 2026), Money(330_000), Money(850_000)),
                    CompromissoDoMes(Periodo(5, 2026), Money(330_000), Money(850_000)),
                    CompromissoDoMes(Periodo(6, 2026), Money(330_000), Money(850_000)),
                    CompromissoDoMes(Periodo(7, 2026), Money(120_000), Money.ZERO),
                    CompromissoDoMes(Periodo(8, 2026), Money(120_000), Money.ZERO),
                    CompromissoDoMes(Periodo(9, 2026), Money.ZERO, Money.ZERO),
                ),
        )

    private val estado =
        VisaoGeralUiState(
            carregando = false,
            periodo = Periodo(3, 2026),
            anos = listOf(2026),
            resumo = Resumo(Money(1_015_000), Money(790_907), Money(224_093), Money.ZERO, 21),
            categorias = listOf(TotalCategoria("1", "Moradia", Money(210_000)), TotalCategoria("2", "Lazer e Bem-estar", Money(120_000))),
            relatorio = relatorio,
            regra =
                ResultadoRegra(
                    Money(1_015_000),
                    listOf(
                        ResultadoFaixa(FaixaRegra.NECESSIDADES, Money(475_000), 50, false),
                        ResultadoFaixa(FaixaRegra.DESEJOS, Money(215_907), 30, false),
                        ResultadoFaixa(FaixaRegra.FUTURO, Money(100_000), 20, false),
                    ),
                ),
        )

    @Test
    fun relatorioCompleto() {
        compose.setContent { ContaCertaTheme { Surface { VisaoGeralConteudo(estado) } } }
        compose.onRoot().captureRoboImage("src/test/screenshots/relatorio_completo.png", roborazziOptions = OPCOES)
    }
}
