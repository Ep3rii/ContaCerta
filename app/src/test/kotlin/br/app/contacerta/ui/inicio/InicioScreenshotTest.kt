package br.app.contacerta.ui.inicio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import br.app.contacerta.domain.calc.Fatura
import br.app.contacerta.domain.calc.FaturaParaPagar
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResultadoFaixa
import br.app.contacerta.domain.calc.ResultadoRegra
import br.app.contacerta.domain.calc.SituacaoFatura
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.ui.components.BarraNavegacao
import br.app.contacerta.ui.lancamentos.ItemLancamento
import br.app.contacerta.ui.lancamentos.OPCOES
import br.app.contacerta.ui.lancamentos.TipoItem
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Screenshots do Início com a barra inferior (spec 003, US2). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class InicioScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val dia = LocalDate(2026, 3, 10)
    private val vazio =
        InicioUiState(
            carregando = false,
            saudacao = Saudacao.BOA_NOITE,
            mes = Periodo(3, 2026),
            mesResumo = Periodo(3, 2026),
            hojePorExtenso = "Terça-feira, 10 de março",
            contas = 10,
        )
    private val carregado =
        vazio.copy(
            contas = 4,
            saldoTotal = Money(482_035),
            receitas = Money(620_000),
            despesas = Money(514_600),
            regra =
                ResultadoRegra(
                    Money(620_000),
                    listOf(
                        ResultadoFaixa(FaixaRegra.NECESSIDADES, Money(322_400), 50, false),
                        ResultadoFaixa(FaixaRegra.DESEJOS, Money(192_200), 30, false),
                        ResultadoFaixa(FaixaRegra.FUTURO, Money(105_400), 20, false),
                    ),
                ),
            ultimas =
                listOf(
                    ItemLancamento("1", dia, "Supermercado", "Alimentação • Nubank", Money(15_290), TipoItem.SAIDA, false),
                    ItemLancamento("2", dia, "Salário", "Receitas • Nubank", Money(620_000), TipoItem.ENTRADA, false),
                    ItemLancamento("3", dia, "Reserva", "Transf", Money(105_400), TipoItem.TRANSFERENCIA, false, "Nubank" to "Poupança"),
                ),
            nuvemLigada = true,
        )

    private fun capturar(
        nome: String,
        estado: InicioUiState,
        escuro: Boolean = false,
        fonte: Float = 1f,
    ) {
        compose.setContent {
            ContaCertaTheme(escuro = escuro) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fonte)) {
                    Surface {
                        Column {
                            Box(Modifier.weight(1f)) { InicioConteudo(estado, AcoesInicio()) }
                            BarraNavegacao("inicio", onNovo = {}) {}
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$nome.png", roborazziOptions = OPCOES)
    }

    @Test
    fun carregado() = capturar("inicio", carregado)

    @Test
    fun escuro() = capturar("inicio_escuro", carregado, escuro = true)

    @Test
    fun vazio() = capturar("inicio_vazio", vazio)

    /** Resumo de outro mês (spec 014): o atalho para o mês atual aparece e a regra mostra o mês. */
    @Test
    fun outroMes() = capturar("inicio_outro_mes", carregado.copy(mesResumo = Periodo(11, 2025)))

    /** Fatura vencendo em 3 dias (spec 017, E3): aviso com "Pagar fatura" no topo. */
    @Test
    fun faturaVencendo() =
        capturar(
            "inicio_fatura",
            carregado.copy(
                faturaParaPagar =
                    FaturaParaPagar(
                        Conta("cc", "Cartão Nubank", TipoConta.CARTAO_CREDITO, cor = 0, icone = "cartao"),
                        Fatura(dia, LocalDate(2026, 3, 13), emptyList(), Money(84_250), Money.ZERO, SituacaoFatura.FECHADA),
                        3,
                    ),
            ),
        )

    /** Fonte do sistema em 200% num aparelho estreito. */
    @Test
    @Config(qualifiers = "w360dp-h1600dp-xxhdpi")
    fun fonteAmpliada() = capturar("inicio_fonte_200", carregado, fonte = 2f)
}
