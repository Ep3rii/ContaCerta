package br.app.contacerta.ui.lancamentos

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import br.app.contacerta.domain.lancamento.CampoLancamento
import br.app.contacerta.domain.lancamento.ErroCampo
import br.app.contacerta.domain.lancamento.FormularioLancamento
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.testutil.Dados
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Tolerância de 1% na comparação: o anti-aliasing de fontes varia um pouco entre Windows e o Linux do CI;
 * mudanças reais de layout passam bem disso.
 */
val OPCOES = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

/** T054 — screenshots da lista (vazio, carregado) e do formulário (carregado, erro). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class LancamentosScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val itens =
        listOf(
            ItemLancamento(
                "1",
                LocalDate(2026, 3, 10),
                "Supermercado",
                "Alimentação • Nubank",
                Money(48_730),
                TipoItem.SAIDA,
                false,
            ),
            ItemLancamento(
                "2",
                LocalDate(2026, 3, 5),
                "Salário",
                "Receitas • Inter",
                Money(1_000_000),
                TipoItem.ENTRADA,
                false,
            ),
            ItemLancamento(
                "3",
                LocalDate(2026, 3, 4),
                "Reserva",
                "TRANSF SAIDA",
                Money(50_000),
                TipoItem.TRANSFERENCIA,
                false,
                "Inter" to "Banco do Brasil",
            ),
            ItemLancamento(
                "4",
                LocalDate(2026, 3, 28),
                "Aluguel",
                "Moradia • Nubank",
                Money(150_000),
                TipoItem.SAIDA,
                true,
            ),
        )

    private fun capturar(
        nome: String,
        escuro: Boolean = false,
        conteudo: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        compose.setContent { ContaCertaTheme(escuro = escuro) { androidx.compose.material3.Surface { conteudo() } } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$nome.png", roborazziOptions = OPCOES)
    }

    @Test
    fun listaVazia() = capturar("lista_vazia") { LancamentosConteudo(ListaUiState(carregando = false), {}, {}, {}, {}) }

    @Test
    fun listaErro() = capturar("lista_erro") { LancamentosConteudo(ListaUiState(carregando = false, erro = true), {}, {}, {}, {}) }

    @Test
    fun listaCarregada() =
        capturar("lista_carregada") {
            LancamentosConteudo(ListaUiState(false, itens), {}, {}, {}, {})
        }

    @Test
    fun listaCarregadaEscuro() =
        capturar("lista_carregada_escuro", escuro = true) {
            LancamentosConteudo(ListaUiState(false, itens), {}, {}, {}, {})
        }

    private val form =
        FormUiState(
            carregando = false,
            form =
                FormularioLancamento(
                    tipo = TipoLancamento.SAIDA,
                    data = LocalDate(2026, 3, 10),
                    contaId = Dados.nubank.id,
                    descricao = "Supermercado",
                    categoriaId = Dados.alimentacao.id,
                    subcategoriaId = Dados.mercado.id,
                    grupoId = Dados.necessidades.id,
                    valorTexto = "487,30",
                ),
            contas = listOf(Dados.nubank, Dados.inter),
            categorias = listOf(Dados.alimentacao, Dados.lazer),
            subcategorias = listOf(Dados.mercado),
            grupos = listOf(Dados.necessidades, Dados.desejos),
        )

    @Test
    fun formularioCarregado() = capturar("formulario_carregado") { LancamentoFormConteudo(form, AcoesForm()) }

    @Test
    fun formularioComErros() =
        capturar("formulario_erros") {
            LancamentoFormConteudo(
                form.copy(
                    form = FormularioLancamento(tipo = TipoLancamento.SAIDA, data = LocalDate(2026, 3, 10)),
                    erros =
                        mapOf(
                            CampoLancamento.DESCRICAO to ErroCampo.OBRIGATORIO,
                            CampoLancamento.VALOR to ErroCampo.VALOR_ZERO,
                            CampoLancamento.CATEGORIA to ErroCampo.OBRIGATORIO,
                        ),
                    falhaGravacao = true,
                ),
                AcoesForm(),
            )
        }
}
