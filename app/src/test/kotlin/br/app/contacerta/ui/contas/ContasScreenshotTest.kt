package br.app.contacerta.ui.contas

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import br.app.contacerta.data.arquivonuvem.VinculoNuvem
import br.app.contacerta.domain.calc.Periodo
import br.app.contacerta.domain.calc.ResumoConta
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Money
import br.app.contacerta.domain.model.TipoConta
import br.app.contacerta.testutil.Dados
import br.app.contacerta.ui.cadastros.AbaCategorias
import br.app.contacerta.ui.cadastros.AcoesCategoria
import br.app.contacerta.ui.cadastros.AcoesContaEdit
import br.app.contacerta.ui.cadastros.AcoesListaCategorias
import br.app.contacerta.ui.cadastros.CadastrosUiState
import br.app.contacerta.ui.cadastros.ContaEditConteudo
import br.app.contacerta.ui.cadastros.ContaEditUiState
import br.app.contacerta.ui.cadastros.ErroConta
import br.app.contacerta.ui.cadastros.FormCategoria
import br.app.contacerta.ui.cadastros.ListaCategorias
import br.app.contacerta.ui.cadastros.PaginaCategoria
import br.app.contacerta.ui.components.CartaoSincronizacaoConteudo
import br.app.contacerta.ui.lancamentos.OPCOES
import br.app.contacerta.ui.sincronizacao.SincronizacaoUiState
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.TimeZone

/** T118 — screenshots da aba Contas, da edição de conta e da tela de categorias. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ContasScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val nubank = Dados.nubank.copy(cor = 0xFF6A1B9A.toInt(), icone = "banco")
    private val carteira =
        Conta("cart", "Carteira", TipoConta.CARTEIRA, saldoInicial = Money(100_00), cor = 0xFF2E7D32.toInt(), icone = "carteira")
    private val estado =
        ContasUiState(
            carregando = false,
            periodo = Periodo(3, 2026),
            anos = listOf(2026),
            consolidado = ResumoConta("", Money(1_000_000), Money(487_30 + 30_00), Money(50_000), Money(50_000), 4),
            ativas =
                listOf(
                    ItemConta(
                        nubank,
                        ResumoConta(nubank.id, Money(1_000_000), Money(48_730), Money(50_000), Money.ZERO, 3),
                        Money(1_001_270),
                    ),
                    ItemConta(
                        carteira,
                        ResumoConta(carteira.id, saidas = Money(30_00), enviadas = Money(50_000), quantidade = 1),
                        Money(70_00),
                    ),
                ),
            arquivadas =
                listOf(
                    ItemConta(Dados.inter.copy(arquivada = true, cor = 0xFFEF6C00.toInt()), ResumoConta(Dados.inter.id), Money.ZERO),
                ),
        )

    @Before
    fun fuso() = TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))

    // 10/03/2026 14:30 em São Paulo.
    private val ligada =
        SincronizacaoUiState(
            carregando = false,
            vinculo = VinculoNuvem("content://x", "contacerta.contacerta", "Google Drive", "", "", 1, 1_773_163_800_000L),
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
    fun contas() = capturar("contas") { ContasConteudo(estado) { CartaoSincronizacaoConteudo(ligada) } }

    /** Fonte do sistema em 200% num aparelho estreito. */
    @Test
    @Config(qualifiers = "w360dp-h1600dp-xxhdpi")
    fun fonteAmpliada() =
        capturar("contas_fonte_200") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                ContasConteudo(estado) { CartaoSincronizacaoConteudo(ligada) }
            }
        }

    @Test
    fun movimento() = capturar("contas_movimento") { MovimentoContasConteudo(estado) }

    @Test
    fun contasEscuro() =
        capturar("contas_escuro", escuro = true) {
            ContasConteudo(estado) { CartaoSincronizacaoConteudo(SincronizacaoUiState(carregando = false)) }
        }

    @Test
    fun reordenar() = capturar("contas_reordenar") { ReordenarContas(listOf(nubank, carteira, Dados.inter), {}, {}) }

    @Test
    fun contasVazia() = capturar("contas_vazia") { ContasConteudo(ContasUiState(carregando = false)) }

    @Test
    fun editarCartao() =
        capturar("conta_cartao") {
            ContaEditConteudo(
                ContaEditUiState(
                    carregando = false,
                    novo = false,
                    nome = "Cartão Nubank",
                    tipo = TipoConta.CARTAO_CREDITO,
                    cor = carteira.cor,
                    icone = "cartao",
                    fechamentoTexto = "5",
                    vencimentoTexto = "",
                    erros = setOf(ErroConta.DIA_VENCIMENTO),
                ),
                AcoesContaEdit(),
            )
        }

    @Test
    fun editarConta() =
        capturar("conta_editar") {
            ContaEditConteudo(
                ContaEditUiState(
                    carregando = false,
                    novo = false,
                    nome = "Carteira",
                    tipo = TipoConta.CARTEIRA,
                    saldoTexto = "100,00",
                    cor = carteira.cor,
                    icone = "carteira",
                ),
                AcoesContaEdit(),
            )
        }

    private val cadastros =
        CadastrosUiState(
            categorias =
                listOf(
                    Dados.alimentacao,
                    Dados.lazer,
                    Dados.lazer.copy(id = "c-car", nome = "Cartão de Crédito", grupoPadraoId = null),
                    Dados.lazer.copy(id = "c-ant", nome = "Viagem 2024", arquivada = true),
                    Dados.receitas,
                    Dados.transfSaida,
                ),
            subcategorias = listOf(Dados.mercado),
            grupos = listOf(Dados.necessidades, Dados.desejos, Dados.transferencia),
        )

    @Test
    fun categorias() = capturar("categorias") { ListaCategorias(cadastros, AbaCategorias.DESPESAS, AcoesListaCategorias()) }

    @Test
    fun paginaCategoria() =
        capturar("categoria_pagina") {
            val a = Dados.alimentacao
            PaginaCategoria(FormCategoria(a.id, a.nome, a.tipo, a.grupoPadraoId), cadastros, AcoesCategoria())
        }
}
