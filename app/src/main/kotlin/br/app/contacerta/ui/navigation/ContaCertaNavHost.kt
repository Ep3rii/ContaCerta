package br.app.contacerta.ui.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.app.contacerta.R
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.components.AvisosRapidos
import br.app.contacerta.ui.components.BarraNavegacao
import br.app.contacerta.ui.components.LocalAbrirMais
import br.app.contacerta.ui.contas.AcoesContas
import br.app.contacerta.ui.contas.ContasScreen
import br.app.contacerta.ui.inicio.AcoesInicio
import br.app.contacerta.ui.inicio.InicioScreen
import br.app.contacerta.ui.visaogeral.AcoesRelatorios
import br.app.contacerta.ui.visaogeral.RelatoriosScreen
import br.app.contacerta.ui.visaogeral.VistaRelatorio

/** Rota da tela "Mais": cadastros, planilhas, segurança e Sobre. Mantém a barra inferior. */
const val ROTA_MAIS = "mais"

/** Rota das entradas e saídas por conta, aberta pela aba Contas. Mantém a barra inferior. */
const val ROTA_MOVIMENTO = "contas/movimento"

/** Rota da importação de planilhas (US4), aberta pelo menu ≡. */
const val ROTA_IMPORTAR = "importar"

/** Rota da tela de Segurança e backup (US8). */
const val ROTA_SEGURANCA = "seguranca"

/** Rota da sincronização por arquivo (spec 002). */
const val ROTA_SINCRONIZACAO = "sincronizacao"

/** Rota da tela Sobre. */
const val ROTA_SOBRE = "sobre"

/** Telas que mantêm a barra inferior, além das abas. */
private val COM_BARRA = listOf(ROTA_MAIS, ROTA_MOVIMENTO, RotaExtrato.ROTA)

/** Navegação do app: quatro abas (Início, Lançamentos, Relatórios e Contas) e o botão + no centro (spec 019). */
@Composable
fun ContaCertaNavHost(navController: NavHostController = rememberNavController()) {
    val snackbar = remember { SnackbarHostState() }
    val escopo = rememberCoroutineScope()
    val avisos = remember(snackbar, escopo) { Avisos(snackbar, escopo) }
    val recursos = LocalResources.current
    val globais: AcoesGlobaisViewModel = hiltViewModel()
    LaunchedEffect(globais) {
        globais.falhas.collect { snackbar.showSnackbar(recursos.getString(R.string.erro_desfazer)) }
    }
    // Vista da aba Relatórios; "Ver detalhes" no Início abre a regra (spec 019, O2).
    var vista by rememberSaveable { mutableStateOf(VistaRelatorio.VISAO_GERAL) }
    val entrada by navController.currentBackStackEntryAsState()
    val rotaAtual = entrada?.destination?.route
    val comBarra = rotaAtual in COM_BARRA || Destino.entries.any { it.rota == rotaAtual }
    val abrirMais = { navController.abrir(ROTA_MAIS) }
    Scaffold(
        snackbarHost = { AvisosRapidos(snackbar) },
        bottomBar = {
            if (comBarra) {
                BarraNavegacao(rotaAtual, onNovo = { navController.abrir(RotaFormulario.novo()) }) { d -> irPara(navController, d) }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Destino.INICIO.rota,
            // Espaço das barras do sistema já aplicado: as telas internas não o somam de novo.
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = TransicoesDeTela.entrar,
            exitTransition = TransicoesDeTela.sair,
            popEnterTransition = TransicoesDeTela.voltarEntrar,
            popExitTransition = TransicoesDeTela.voltarSair,
            predictivePopEnterTransition = TransicoesDeTela.gestoEntrar,
            predictivePopExitTransition = TransicoesDeTela.gestoSair,
        ) {
            tela(Destino.INICIO.rota) {
                InicioScreen(
                    AcoesInicio(
                        onNovo = { navController.abrir(RotaFormulario.novo(it)) },
                        onEditar = { navController.abrir(RotaFormulario.editar(it)) },
                        onRelatorios = { irPara(navController, Destino.RELATORIOS) },
                        onRegra = {
                            vista = VistaRelatorio.REGRA
                            irPara(navController, Destino.RELATORIOS)
                        },
                        onContas = { irPara(navController, Destino.CONTAS) },
                        onVerTodas = { irPara(navController, Destino.LANCAMENTOS) },
                        onNuvem = { navController.abrir(ROTA_SINCRONIZACAO) },
                        onMenu = abrirMais,
                        onFatura = { navController.abrir(RotaFaturas.de(it)) },
                    ),
                )
            }
            // As abas principais mostram o ≡ no topo (spec 015).
            tela(Destino.LANCAMENTOS.rota) {
                CompositionLocalProvider(LocalAbrirMais provides abrirMais) { ListaNaNavegacao(navController, avisos, globais, null) }
            }
            tela(Destino.RELATORIOS.rota) {
                CompositionLocalProvider(LocalAbrirMais provides abrirMais) {
                    RelatoriosScreen(
                        vista,
                        { vista = it },
                        AcoesRelatorios(
                            onAbrirCategoria = { navController.abrir(RotaRegra.detalhe(it)) },
                            onAjustarMetas = { navController.abrir(RotaRegra.METAS) },
                            onGuardar = { navController.abrir(RotaFormulario.novo(TipoLancamento.TRANSFERENCIA)) },
                            onMensagem = avisos::mostrar,
                        ),
                    )
                }
            }
            tela(Destino.CONTAS.rota) {
                CompositionLocalProvider(LocalAbrirMais provides abrirMais) {
                    ContasScreen(
                        AcoesContas(
                            onAbrirLancamentos = { navController.abrir(RotaExtrato.de(it)) },
                            onEditarConta = { navController.abrir(RotaCadastros.conta(it)) },
                            onMovimento = { navController.abrir(ROTA_MOVIMENTO) },
                            onTransferir = { navController.abrir(RotaFormulario.novo(TipoLancamento.TRANSFERENCIA)) },
                            onFaturas = { navController.abrir(RotaFaturas.de(it)) },
                        ),
                    )
                }
            }
            rotasDeApoio(navController, avisos, globais)
        }
    }
}

/** Abre uma tela sobre a atual; um toque duplo não a abre duas vezes. */
internal fun NavHostController.abrir(rota: String) = navigate(rota) { launchSingleTop = true }

/** Navega para um destino da barra inferior, preservando o estado das outras abas. */
internal fun irPara(
    navController: NavHostController,
    destino: Destino,
) {
    // Fecha antes as telas abertas sobre a aba (extrato, menu): tocar na aba mostra sempre a tela dela.
    while (Destino.entries.none { it.rota == navController.currentDestination?.route }) {
        if (!navController.popBackStack()) break
    }
    navController.navigate(destino.rota) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
