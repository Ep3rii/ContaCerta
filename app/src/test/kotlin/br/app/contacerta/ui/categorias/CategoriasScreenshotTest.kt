package br.app.contacerta.ui.categorias

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import br.app.contacerta.domain.calc.Alertas
import br.app.contacerta.domain.calc.ItemDetalhe
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.Regra503020
import br.app.contacerta.domain.calc.Resumo
import br.app.contacerta.domain.calc.TotalCategoria
import br.app.contacerta.domain.model.ConfigUsuario
import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Grupo
import br.app.contacerta.domain.model.Money
import br.app.contacerta.ui.components.FaixaDeVistas
import br.app.contacerta.ui.lancamentos.OPCOES
import br.app.contacerta.ui.mais.MetasConteudo
import br.app.contacerta.ui.mais.MetasUiState
import br.app.contacerta.ui.theme.ContaCertaTheme
import br.app.contacerta.ui.visaogeral.VistaRelatorio
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** T129 — screenshots da regra 50/30/20 (com e sem receitas), do detalhe por subcategoria e das metas. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class CategoriasScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val grupos =
        listOf(
            Grupo("nec", "Necessidades", FaixaRegra.NECESSIDADES),
            Grupo("des", "Desejos", FaixaRegra.DESEJOS),
            Grupo("fut", "Futuro financeiro", FaixaRegra.FUTURO),
        )
    private val despesas =
        listOf(
            TotalCategoria("mor", "Moradia", Money(4_000_00)),
            TotalCategoria("lazer", "Lazer e Bem-estar", Money(2_000_00)),
            TotalCategoria("ali", "Alimentação", Money(2_000_00)),
            TotalCategoria("inv", "Investimentos", Money(1_000_00)),
        )

    private fun estado(
        receitas: Long,
        porGrupo: Map<String, Long>,
    ): CategoriasUiState {
        val regra = Regra503020.calcular(Money(receitas), porGrupo.mapValues { Money(it.value) }, grupos, ConfigUsuario())
        val resumo = Resumo(Money(receitas), Money(9_000_00), Money(receitas - 9_000_00), Money.ZERO, 12)
        return CategoriasUiState(false, Periodo(3, 2026), listOf(2026), regra, Alertas.gerar(resumo, regra, despesas), despesas)
    }

    private fun capturar(
        nome: String,
        escuro: Boolean = false,
        conteudo: @Composable () -> Unit,
    ) {
        compose.setContent { ContaCertaTheme(escuro = escuro) { Surface { conteudo() } } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$nome.png", roborazziOptions = OPCOES)
    }

    private val quickstart = estado(10_000_00, mapOf("nec" to 6_000_00, "des" to 2_000_00, "fut" to 1_000_00))

    @Test
    fun regraComReceitas() =
        capturar("regra_503020") {
            // Spec 019: a regra é a segunda vista da aba Relatórios.
            CategoriasConteudo(quickstart, vistas = { FaixaDeVistas(VistaRelatorio.REGRA) {} })
        }

    @Test
    fun regraEscuro() = capturar("regra_503020_escuro", escuro = true) { CategoriasConteudo(quickstart) }

    /** Gastos acima da renda e fonte do sistema em 200%. */
    @Test
    @Config(qualifiers = "w360dp-h1600dp-xxhdpi")
    fun regraFonteAmpliada() =
        capturar("regra_fonte_200") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                CategoriasConteudo(estado(8_000_00, mapOf("nec" to 6_000_00, "des" to 2_000_00)))
            }
        }

    @Test
    fun regraSemReceitas() = capturar("regra_sem_receitas") { CategoriasConteudo(estado(0, mapOf("nec" to 9_000_00))) }

    @Test
    fun detalhe() =
        capturar("categoria_detalhe") {
            DetalheConteudo(
                DetalheUiState(
                    false,
                    "Alimentação",
                    Periodo(3, 2026),
                    listOf(ItemDetalhe("mer", "Mercado", Money(1_500_00)), ItemDetalhe(null, "Sem subcategoria", Money(500_00))),
                ),
            )
        }

    @Test
    fun metasInvalidas() = capturar("metas_invalidas") { MetasConteudo(MetasUiState(false, "60", "30", "20"), { _, _ -> }, {}, {}) }
}
