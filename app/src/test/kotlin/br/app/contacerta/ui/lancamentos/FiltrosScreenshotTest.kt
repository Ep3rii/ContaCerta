package br.app.contacerta.ui.lancamentos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import br.app.contacerta.domain.filter.CampoOrdenacao
import br.app.contacerta.domain.filter.FiltroLancamentos
import br.app.contacerta.domain.filter.Ordenacao
import br.app.contacerta.domain.filter.TotaisFiltro
import br.app.contacerta.domain.model.Money
import br.app.contacerta.testutil.Dados
import br.app.contacerta.ui.components.RodapeTotais
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** T082 — screenshots da lista filtrada (busca, ordenação, rodapé) e do painel de filtros. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class FiltrosScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val itens =
        listOf(
            ItemLancamento(
                "1",
                LocalDate(2026, 3, 10),
                "Supermercado Pão de Açúcar",
                "Alimentação • Nubank",
                Money(48_730),
                TipoItem.SAIDA,
                false,
            ),
            ItemLancamento("2", LocalDate(2026, 3, 10), "Padaria", "Alimentação • Nubank", Money(2_350), TipoItem.SAIDA, false),
            ItemLancamento("3", LocalDate(2026, 3, 2), "Feira", "Alimentação • Nubank", Money(9_100), TipoItem.SAIDA, false),
        )

    private val filtrado =
        ListaUiState(
            carregando = false,
            anos = listOf(2026),
            filtro = FiltroLancamentos(texto = "pao", contaId = Dados.nubank.id, categoriaId = Dados.alimentacao.id),
            ordenacao = Ordenacao(CampoOrdenacao.SAIDA, crescente = false),
            totais = TotaisFiltro(3, Money.ZERO, Money(60_180)),
            contas = listOf(Dados.nubank, Dados.inter),
            categorias = listOf(Dados.alimentacao, Dados.lazer),
            grupos = listOf(Dados.necessidades, Dados.desejos),
        )

    private fun capturar(
        nome: String,
        escuro: Boolean = false,
        conteudo: @Composable () -> Unit,
    ) {
        compose.setContent { ContaCertaTheme(escuro = escuro) { Surface { conteudo() } } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$nome.png", roborazziOptions = OPCOES)
    }

    @Composable
    private fun TelaFiltrada(estado: ListaUiState) {
        Column(Modifier.fillMaxSize()) {
            BarraConsulta(estado, {}, {}, {}, {})
            Column(Modifier.weight(1f)) { ListaParaScreenshot(estado, itens.map { LinhaLista.Item(it) }) }
            RodapeTotais(estado)
        }
    }

    @Test
    fun listaFiltrada() = capturar("filtros_lista") { TelaFiltrada(filtrado) }

    @Test
    fun listaFiltradaEscuro() = capturar("filtros_lista_escuro", escuro = true) { TelaFiltrada(filtrado) }

    @Test
    fun semResultados() =
        capturar("filtros_sem_resultados") {
            Column(Modifier.fillMaxSize()) {
                BarraConsulta(filtrado, {}, {}, {}, {})
                ListaParaScreenshot(filtrado.copy(totais = TotaisFiltro(0, Money.ZERO, Money.ZERO)), emptyList())
            }
        }

    @Test
    fun painelDeFiltros() =
        capturar("filtros_painel") {
            FiltrosConteudo(
                filtrado.copy(filtro = filtrado.filtro.copy(dataInicial = LocalDate(2026, 3, 1), dataFinal = LocalDate(2026, 3, 31))),
                {},
                {},
                {},
            )
        }
}
