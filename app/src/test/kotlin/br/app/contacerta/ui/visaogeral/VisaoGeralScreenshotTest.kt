package br.app.contacerta.ui.visaogeral

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import br.app.contacerta.domain.calc.GraficoDoPeriodo
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.calc.TotalDia
import br.app.contacerta.domain.model.FormaTransacao
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.components.BarraNavegacao
import br.app.contacerta.ui.components.FaixaDeVistas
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

/** T072 — screenshots da visão geral (vazio, carregado, tema escuro). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h1600dp-xxhdpi")
class VisaoGeralScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val categorias =
        listOf(
            TotalCategoria("1", "Moradia", Money(210_000)),
            TotalCategoria("2", "Lazer e Bem-estar", Money(120_000)),
            TotalCategoria("3", "Poupança e Investimentos", Money(100_000)),
            TotalCategoria("4", "Dívidas e Ônus Reais", Money(95_000)),
            TotalCategoria("5", "Transporte", Money(68_215)),
            TotalCategoria("6", "Alimentação", Money(48_730)),
            TotalCategoria("7", "Educação", Money(38_900)),
            TotalCategoria("8", "Impostos e Taxas", Money(31_240)),
            TotalCategoria("9", "Saques", Money(30_000)),
        )

    private val dias =
        listOf(
            TotalDia(LocalDate(2026, 1, 15), Money(850_000), Money(556_953)),
            TotalDia(LocalDate(2026, 2, 14), Money(892_000), Money(467_449)),
            TotalDia(LocalDate(2026, 3, 2), Money(850_000), Money(120_000)),
            TotalDia(LocalDate(2026, 3, 9), Money(165_000), Money(310_000)),
            TotalDia(LocalDate(2026, 3, 10), Money.ZERO, Money(96_400)),
            TotalDia(LocalDate(2026, 3, 12), Money.ZERO, Money(41_250)),
            TotalDia(LocalDate(2026, 3, 18), Money.ZERO, Money(139_257)),
            TotalDia(LocalDate(2026, 3, 27), Money.ZERO, Money(84_000)),
        )

    private fun grafico(periodo: Periodo) = GraficoDoPeriodo.calcular(dias, periodo)

    private fun com(periodo: Periodo) = carregado.copy(periodo = periodo, grafico = grafico(periodo))

    private val carregado =
        VisaoGeralUiState(
            carregando = false,
            periodo = Periodo(3, 2026),
            anos = listOf(2026, 2025),
            resumo = Resumo(Money(1_015_000), Money(790_907), Money(224_093), Money(75_000), 21),
            grafico = grafico(Periodo(3, 2026)),
            categorias = categorias.take(7) + TotalCategoria(null, "Outras", Money(61_240)),
            formas = listOf(FormaTransacao.CREDITO to Money(420_000), FormaTransacao.PIX to Money(280_907), null to Money(90_000)),
        )

    private fun capturar(
        nome: String,
        escuro: Boolean = false,
        conteudo: @Composable () -> Unit,
    ) {
        compose.setContent { ContaCertaTheme(escuro = escuro) { Surface { conteudo() } } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$nome.png", roborazziOptions = OPCOES)
    }

    @Test
    fun vazio() = capturar("visao_geral_vazia") { VisaoGeralConteudo(VisaoGeralUiState(carregando = false)) }

    @Test
    fun carregado() =
        capturar("visao_geral_carregada") {
            // Spec 019: a aba Relatórios mostra a faixa Visão geral | Regra 50/30/20 abaixo do período.
            VisaoGeralConteudo(carregado, vistas = { FaixaDeVistas(VistaRelatorio.VISAO_GERAL) {} })
        }

    @Test
    fun carregadoEscuro() = capturar("visao_geral_carregada_escuro", escuro = true) { VisaoGeralConteudo(carregado) }

    @Test
    fun semana() = capturar("visao_geral_semana") { VisaoGeralConteudo(com(Periodo.semana(LocalDate(2026, 3, 10)))) }

    @Test
    fun personalizado() =
        capturar("visao_geral_personalizado") {
            VisaoGeralConteudo(com(Periodo.entre(LocalDate(2026, 2, 20), LocalDate(2026, 3, 10))))
        }

    @Test
    fun ano() = capturar("visao_geral_ano") { VisaoGeralConteudo(com(Periodo(0, 2026))) }

    @Test
    fun todoOPeriodo() = capturar("visao_geral_tudo") { VisaoGeralConteudo(com(Periodo.TODOS)) }

    @Test
    fun resultadoNegativoSemDespesasPorCategoria() =
        capturar("visao_geral_negativo") {
            VisaoGeralConteudo(
                carregado.copy(
                    resumo = Resumo(Money(100_00), Money(250_00), Money(-150_00), Money.ZERO, 3),
                    categorias = emptyList(),
                ),
            )
        }

    @Test
    fun erro() = capturar("visao_geral_erro") { VisaoGeralConteudo(VisaoGeralUiState(carregando = false, erro = true)) }

    @Test
    fun anoSemValores() =
        capturar("visao_geral_ano_sem_valores") {
            VisaoGeralConteudo(
                carregado.copy(
                    grafico = grafico(Periodo(6, 2026)),
                    categorias = emptyList(),
                ),
            )
        }

    /** R3/R4: fonte do sistema em 200% num aparelho estreito (360dp). */
    @Test
    @Config(qualifiers = "w360dp-h1600dp-xxhdpi")
    fun fonteAmpliada() =
        capturar("visao_geral_fonte_200") {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale = 2f)) {
                Column {
                    BarraNavegacao(rotaAtual = "visao_geral", onNovo = {}) {}
                    VisaoGeralConteudo(carregado)
                }
            }
        }
}
