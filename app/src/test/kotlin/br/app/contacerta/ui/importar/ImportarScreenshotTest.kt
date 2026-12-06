package br.app.contacerta.ui.importar

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import br.app.contacerta.domain.importacao.ImportacaoRegistrada
import br.app.contacerta.domain.importacao.ModoImportacao
import br.app.contacerta.domain.importacao.PlanoImportacao
import br.app.contacerta.domain.importacao.ResumoImportacao
import br.app.contacerta.ui.lancamentos.OPCOES
import br.app.contacerta.ui.theme.ContaCertaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** T105 — screenshots da importação: início com desfazer, modo, progresso, resumo e erro. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ImportarScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    // A data da última importação é exibida no fuso do aparelho: fixa o fuso para a imagem ser igual no CI.
    private val fusoOriginal = java.util.TimeZone.getDefault()

    @Before
    fun fixarFuso() = java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("America/Sao_Paulo"))

    @After
    fun restaurarFuso() = java.util.TimeZone.setDefault(fusoOriginal)

    private val resumo =
        ResumoImportacao(
            abasLidas = listOf("Lançamentos", "Carteira"),
            abasIgnoradas = listOf("Resumo"),
            importados = 1_284,
            duplicados = 12,
            semData = 3,
            semValor = 2,
            invalidas = 1,
            contasCriadas = listOf("C6 Bank", "Carteira"),
            categoriasCriadas = listOf("Pets"),
            subcategoriasCriadas = listOf("Ração", "Veterinário"),
            gruposCriados = emptyList(),
        )

    private fun plano(modo: ModoImportacao) =
        PlanoImportacao("imp", "financas-2025.xlsx", modo, resumo, emptyList(), emptyList(), emptyList(), emptyList(), emptyList())

    private fun capturar(
        nome: String,
        escuro: Boolean = false,
        conteudo: @Composable () -> Unit,
    ) {
        compose.setContent { ContaCertaTheme(escuro = escuro) { Surface { conteudo() } } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$nome.png", roborazziOptions = OPCOES)
    }

    @Test
    fun inicioComDesfazer() =
        capturar("importar_inicio") {
            ImportarConteudo(
                ImportarUiState(
                    desfazivel =
                        ImportacaoRegistrada(
                            "imp",
                            "financas-2025.xlsx",
                            1_773_100_800_000,
                            ModoImportacao.ACRESCENTAR,
                            1_284,
                            false,
                        ),
                ),
                AcoesImportar(),
            )
        }

    @Test
    fun escolhaDoModo() =
        capturar("importar_modo") {
            ImportarConteudo(ImportarUiState(EtapaImportacao.EscolhendoModo("financas-2025.xlsx")), AcoesImportar())
        }

    @Test
    fun progresso() =
        capturar("importar_progresso") {
            ImportarConteudo(ImportarUiState(EtapaImportacao.Lendo("financas-2025.xlsx", 4_200)), AcoesImportar())
        }

    @Test
    fun resumoAcrescentar() =
        capturar("importar_resumo") {
            ImportarConteudo(ImportarUiState(EtapaImportacao.Resumo(plano(ModoImportacao.ACRESCENTAR))), AcoesImportar())
        }

    @Test
    fun resumoEscuro() =
        capturar("importar_resumo_escuro", escuro = true) {
            ImportarConteudo(ImportarUiState(EtapaImportacao.Resumo(plano(ModoImportacao.SUBSTITUIR))), AcoesImportar())
        }

    @Test
    fun erroDeFormato() =
        capturar("importar_erro") {
            ImportarConteudo(ImportarUiState(EtapaImportacao.Erro(ErroImportacao.FORMATO)), AcoesImportar())
        }
}
