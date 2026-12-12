package br.app.contacerta.ui.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.app.contacerta.BuildConfig
import br.app.contacerta.R
import br.app.contacerta.domain.model.TipoLancamento
import br.app.contacerta.ui.cadastros.CategoriasEditScreen
import br.app.contacerta.ui.cadastros.ContaEditScreen
import br.app.contacerta.ui.cadastros.ContaEditViewModel
import br.app.contacerta.ui.categorias.CategoriasScreen
import br.app.contacerta.ui.categorias.DetalheCategoriaScreen
import br.app.contacerta.ui.categorias.DetalheCategoriaViewModel
import br.app.contacerta.ui.components.AvisosRapidos
import br.app.contacerta.ui.components.BarraNavegacao
import br.app.contacerta.ui.components.LocalAbrirMais
import br.app.contacerta.ui.contas.AcoesContas
import br.app.contacerta.ui.contas.ContasScreen
import br.app.contacerta.ui.contas.MovimentoContasScreen
import br.app.contacerta.ui.faturas.FaturasScreen
import br.app.contacerta.ui.importar.ImportarScreen
import br.app.contacerta.ui.inicio.AcoesInicio
import br.app.contacerta.ui.inicio.InicioScreen
import br.app.contacerta.ui.lancamentos.LancamentoFormScreen
import br.app.contacerta.ui.lancamentos.LancamentosScreen
import br.app.contacerta.ui.mais.AcoesMais
import br.app.contacerta.ui.mais.MaisScreen
import br.app.contacerta.ui.mais.MaisViewModel
import br.app.contacerta.ui.mais.MetasScreen
import br.app.contacerta.ui.mais.SobreScreen
import br.app.contacerta.ui.seguranca.SegurancaScreen
import br.app.contacerta.ui.sincronizacao.SincronizacaoScreen
import br.app.contacerta.ui.visaogeral.VisaoGeralScreen
import kotlinx.coroutines.launch

/** Rota da lista completa de lançamentos ("Ver todas" no Início). Mantém a barra inferior. */
const val ROTA_LANCAMENTOS = "lancamentos"

/** Rota da tela "Mais": cadastros, planilhas, segurança e Sobre. Mantém a barra inferior. */
const val ROTA_MAIS = "mais"

/** Rota das entradas e saídas por conta, aberta pela aba Contas. Mantém a barra inferior. */
const val ROTA_MOVIMENTO = "contas/movimento"

/** Rota da importação de planilhas (US4), aberta pela aba Mais. */
const val ROTA_IMPORTAR = "importar"

/** Rota da tela de Segurança e backup (US8). */
const val ROTA_SEGURANCA = "seguranca"

/** Rota da sincronização por arquivo (spec 002). */
const val ROTA_SINCRONIZACAO = "sincronizacao"

/** Rota da tela Sobre. */
const val ROTA_SOBRE = "sobre"

@Composable
fun ContaCertaNavHost(navController: NavHostController = rememberNavController()) {
    val snackbar = remember { SnackbarHostState() }
    val escopo = rememberCoroutineScope()
    val recursos = LocalResources.current
    val globais: AcoesGlobaisViewModel = hiltViewModel()
    LaunchedEffect(globais) {
        globais.falhas.collect { snackbar.showSnackbar(recursos.getString(R.string.erro_desfazer)) }
    }
    val entrada by navController.currentBackStackEntryAsState()
    val rotaAtual = entrada?.destination?.route
    val comBarra = rotaAtual in listOf(ROTA_LANCAMENTOS, ROTA_MAIS, ROTA_MOVIMENTO) || Destino.entries.any { it.rota == rotaAtual }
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
                        onRegra = { irPara(navController, Destino.REGRA) },
                        onContas = { irPara(navController, Destino.CONTAS) },
                        onVerTodas = { navController.abrir(ROTA_LANCAMENTOS) },
                        onNuvem = { navController.abrir(ROTA_SINCRONIZACAO) },
                        onMenu = { navController.abrir(ROTA_MAIS) },
                        onFatura = { navController.abrir(RotaFaturas.de(it)) },
                    ),
                )
            }
            tela(Destino.RELATORIOS.rota) {
                // As abas principais mostram o ≡ no topo (spec 015).
                CompositionLocalProvider(LocalAbrirMais provides { navController.abrir(ROTA_MAIS) }) {
                    VisaoGeralScreen(
                        onAbrirCategoria = { navController.abrir(RotaRegra.detalhe(it)) },
                        onMensagem = { m ->
                            escopo.launch {
                                snackbar.currentSnackbarData?.dismiss()
                                snackbar.showSnackbar(m)
                            }
                        },
                    )
                }
            }
            tela(ROTA_LANCAMENTOS) {
                LancamentosScreen(
                    onVoltar = { navController.popBackStack() },
                    onExcluido = { excluidos ->
                        escopo.launch {
                            // O "Desfazer" não espera na fila atrás de outra mensagem (ex.: "Lançamento salvo").
                            snackbar.currentSnackbarData?.dismiss()
                            // SnackbarDuration.Long mantém o "Desfazer" visível por pelo menos 5 s (FR-003).
                            val r =
                                snackbar.showSnackbar(
                                    message =
                                        recursos.getString(
                                            if (excluidos.any { it.repetirDia != null }) R.string.excluido_repeticao else R.string.excluido,
                                        ),
                                    actionLabel = recursos.getString(R.string.desfazer),
                                    duration = SnackbarDuration.Long,
                                )
                            if (r == SnackbarResult.ActionPerformed) globais.desfazer(excluidos)
                        }
                    },
                    onFalha = { escopo.launch { snackbar.showSnackbar(recursos.getString(R.string.erro_exclusao)) } },
                    onNovo = { navController.navigate(RotaFormulario.novo()) },
                    onEditar = { navController.navigate(RotaFormulario.editar(it)) },
                    onDuplicar = { navController.navigate(RotaFormulario.duplicar(it)) },
                    onMensagem = { m ->
                        escopo.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            snackbar.showSnackbar(m)
                        }
                    },
                )
            }
            tela(Destino.CONTAS.rota) {
                // As abas principais mostram o ≡ no topo (spec 015).
                CompositionLocalProvider(LocalAbrirMais provides { navController.abrir(ROTA_MAIS) }) {
                    ContasScreen(
                        AcoesContas(
                            onAbrirLancamentos = { navController.abrir(ROTA_LANCAMENTOS) },
                            onEditarConta = { navController.abrir(RotaCadastros.conta(it)) },
                            onMovimento = { navController.abrir(ROTA_MOVIMENTO) },
                            onTransferir = { navController.abrir(RotaFormulario.novo(TipoLancamento.TRANSFERENCIA)) },
                            onSincronizacao = { navController.abrir(ROTA_SINCRONIZACAO) },
                            onFaturas = { navController.abrir(RotaFaturas.de(it)) },
                        ),
                    )
                }
            }
            tela(RotaFaturas.ROTA, arguments = listOf(navArgument(RotaFaturas.ARG_ID) { type = NavType.StringType })) {
                FaturasScreen(onVoltar = { navController.popBackStack() })
            }
            tela(ROTA_MOVIMENTO) {
                MovimentoContasScreen(
                    onVoltar = { navController.popBackStack() },
                    onAbrirLancamentos = { navController.abrir(ROTA_LANCAMENTOS) },
                )
            }
            tela(
                route = RotaCadastros.CONTA,
                arguments =
                    listOf(
                        navArgument(ContaEditViewModel.ARG_ID) {
                            type = NavType.StringType
                            nullable = true
                        },
                    ),
            ) { ContaEditScreen(onConcluir = { navController.popBackStack() }) }
            tela(RotaCadastros.CATEGORIAS) { CategoriasEditScreen(onVoltar = { navController.popBackStack() }) }
            tela(Destino.REGRA.rota) {
                // As abas principais mostram o ≡ no topo (spec 015).
                CompositionLocalProvider(LocalAbrirMais provides { navController.abrir(ROTA_MAIS) }) {
                    CategoriasScreen(
                        onAbrirCategoria = { navController.navigate(RotaRegra.detalhe(it)) },
                        onAjustarMetas = { navController.navigate(RotaRegra.METAS) },
                        onGuardar = { navController.abrir(RotaFormulario.novo(TipoLancamento.TRANSFERENCIA)) },
                    )
                }
            }
            tela(
                route = RotaRegra.DETALHE,
                arguments = listOf(navArgument(DetalheCategoriaViewModel.ARG_ID) { type = NavType.StringType }),
            ) { DetalheCategoriaScreen(onVoltar = { navController.popBackStack() }) }
            tela(RotaRegra.METAS) { MetasScreen(onConcluir = { navController.popBackStack() }) }
            tela(ROTA_MAIS) {
                val mais: MaisViewModel = hiltViewModel()
                MaisScreen(
                    AcoesMais(
                        onImportar = { navController.navigate(ROTA_IMPORTAR) },
                        onExportar = {
                            mais.pedirExportacao()
                            navController.abrir(ROTA_LANCAMENTOS)
                        },
                        onCategorias = { navController.navigate(RotaCadastros.CATEGORIAS) },
                        onMetas = { navController.navigate(RotaRegra.METAS) },
                        onConta = { navController.navigate(ROTA_SINCRONIZACAO) },
                        onSeguranca = { navController.navigate(ROTA_SEGURANCA) },
                        onSobre = { navController.navigate(ROTA_SOBRE) },
                    ),
                    onVoltar = { navController.popBackStack() },
                )
            }
            tela(ROTA_SEGURANCA) { SegurancaScreen(onVoltar = { navController.popBackStack() }) }
            tela(ROTA_SINCRONIZACAO) { SincronizacaoScreen(onVoltar = { navController.popBackStack() }) }
            tela(ROTA_SOBRE) { SobreScreen(BuildConfig.VERSION_NAME, onVoltar = { navController.popBackStack() }) }
            tela(ROTA_IMPORTAR) { ImportarScreen(onVoltar = { navController.popBackStack() }) }
            tela(
                route = RotaFormulario.PADRAO,
                arguments =
                    listOf(
                        navArgument(RotaFormulario.ARG_ID) {
                            type = NavType.StringType
                            nullable = true
                        },
                        navArgument(RotaFormulario.ARG_DUPLICAR) {
                            type = NavType.StringType
                            nullable = true
                        },
                        navArgument(RotaFormulario.ARG_TIPO) {
                            type = NavType.StringType
                            nullable = true
                        },
                    ),
            ) { entrada ->
                LancamentoFormScreen(onConcluir = { mensagem ->
                    // Evita um segundo pop (toque duplo, ou Voltar junto com Salvar) que esvaziaria a pilha.
                    if (entrada.lifecycle.currentState == Lifecycle.State.RESUMED) {
                        navController.popBackStack()
                        if (mensagem != null) {
                            escopo.launch {
                                snackbar.currentSnackbarData?.dismiss()
                                snackbar.showSnackbar(mensagem)
                            }
                        }
                    }
                })
            }
        }
    }
}

/** Abre uma tela sobre a atual; um toque duplo não a abre duas vezes. */
private fun NavHostController.abrir(rota: String) = navigate(rota) { launchSingleTop = true }

/** Navega para um destino da barra inferior, preservando o estado das outras abas. */
private fun irPara(
    navController: NavHostController,
    destino: Destino,
) {
    // Fecha antes as telas abertas sobre a aba (lista, menu): tocar na aba mostra sempre a tela dela.
    while (Destino.entries.none { it.rota == navController.currentDestination?.route }) {
        if (!navController.popBackStack()) break
    }
    navController.navigate(destino.rota) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
