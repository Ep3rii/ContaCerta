package br.app.contacerta.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import br.app.contacerta.domain.calc.SelecaoDeDatas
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

/** Seletores e calendário próprios do app (spec 006, US6). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class EscolhaScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val categorias =
        listOf(
            "Alimentação",
            "Contas Essenciais",
            "Educação",
            "Lazer e Bem-estar",
            "Moradia",
            "Saúde",
            "Transporte",
            "Compras",
            "Doações",
            "Impostos",
        )
            .map { it to it }

    private fun capturar(
        nome: String,
        escuro: Boolean = false,
        conteudo: @Composable () -> Unit,
    ) {
        compose.setContent { ContaCertaTheme(escuro = escuro) { Surface { conteudo() } } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$nome.png", roborazziOptions = OPCOES)
    }

    @Test
    fun listaCurta() =
        capturar("escolha_lista") {
            ListaEscolha("Bloquear após", listOf(0 to "Imediatamente", 1 to "1 minuto", 5 to "5 minutos", 15 to "15 minutos"), 1, {}, "t")
        }

    @Test
    fun listaComBusca() = capturar("escolha_busca", escuro = true) { ListaEscolha("Categoria", categorias, "Moradia", {}, "t") }

    @Test
    fun calendarioData() =
        capturar("calendario_data") {
            val dia = LocalDate(2026, 3, 18)
            Calendario(SelecaoDeDatas(dia, dia, intervalo = false), LocalDate(2026, 3, 10), {}, Modifier.padding(16.dp))
        }

    @Test
    fun calendarioIntervalo() =
        capturar("calendario_intervalo", escuro = true) {
            Calendario(SelecaoDeDatas(LocalDate(2026, 3, 9), LocalDate(2026, 3, 20), intervalo = true), LocalDate(2026, 3, 10), {
            }, Modifier.padding(16.dp))
        }

    /** Spec 020: campos De e Até, com o Até em destaque, atalhos e o calendário. */
    @Test
    fun datasPersonalizadas() =
        capturar("datas_personalizadas") {
            val selecao = SelecaoDeDatas(LocalDate(2026, 3, 5), null, intervalo = true, editandoFim = true)
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CamposDeDatas(selecao, {}, {})
                FaixaDeAtalhos {}
                Calendario(selecao, LocalDate(2026, 3, 10), {})
            }
        }

    @Test
    fun campos() =
        capturar("escolha_campos") {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SeletorOpcoes("Conta", listOf("a" to "Nubank", "b" to "Itaú"), "a", {}, "conta")
                Cartao { LinhaSelecao("Categoria", categorias, "Saúde", null, {}, "cat") }
                MenuIcone(Icons.Filled.MoreVert, "Mais", true, {}, listOf(OpcaoMenu("Editar") {}, OpcaoMenu("Excluir") {}))
            }
        }
}
