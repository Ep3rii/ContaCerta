package br.app.contacerta.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.app.contacerta.BuildConfig
import br.app.contacerta.R
import br.app.contacerta.ui.cadastros.CategoriasEditScreen
import br.app.contacerta.ui.cadastros.ContaEditScreen
import br.app.contacerta.ui.cadastros.ContaEditViewModel
import br.app.contacerta.ui.cadastros.GruposEditScreen
import br.app.contacerta.ui.categorias.CategoriasScreen
import br.app.contacerta.ui.categorias.DetalheCategoriaScreen
import br.app.contacerta.ui.categorias.DetalheCategoriaViewModel
import br.app.contacerta.ui.conta.ContaSincronizacaoScreen
import br.app.contacerta.ui.conta.EntrarScreen
import br.app.contacerta.ui.contas.ContasScreen
import br.app.contacerta.ui.importar.ImportarScreen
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

/** Identificador do botão "Novo lançamento" para testes de UI. */
const val TAG_NOVO_LANCAMENTO = "fab_novo_lancamento"

/** Destinos principais da barra inferior (FR-038). */
enum class Destino(
    val rota: String,
    @StringRes val rotulo: Int,
    val icone: ImageVector,
) {
    VISAO_GERAL("visao_geral", R.string.nav_visao_geral, Icons.Filled.Home),
    LANCAMENTOS("lancamentos", R.string.nav_lancamentos, Icons.AutoMirrored.Filled.List),
    CONTAS("contas", R.string.nav_contas, Icons.Filled.AccountBalance),
    CATEGORIAS("categorias", R.string.nav_categorias, Icons.Filled.PieChart),
    MAIS("mais", R.string.nav_mais, Icons.Filled.MoreHoriz),
}

/** Rota da importação de planilhas (US4), aberta pela aba Mais. */
const val ROTA_IMPORTAR = "importar"

/** Rotas da gestão de cadastros (US5). */
object RotaCadastros {
    const val CONTA = "conta?${ContaEditViewModel.ARG_ID}={${ContaEditViewModel.ARG_ID}}"

    // Prefixo próprio: "categorias" já é a rota da aba Categorias da barra inferior.
    const val CATEGORIAS = "cadastros/categorias"
    const val GRUPOS = "cadastros/grupos"

    fun conta(id: String?) = if (id == null) "conta" else "conta?${ContaEditViewModel.ARG_ID}=$id"
}

/** Rotas da regra 50/30/20 (US6). */
object RotaRegra {
    const val DETALHE = "detalhe-categoria/{${DetalheCategoriaViewModel.ARG_ID}}"
    const val METAS = "metas"

    fun detalhe(categoriaId: String) = "detalhe-categoria/$categoriaId"
}

/** Rotas da conta na nuvem (US7). */
object RotaConta {
    const val CONTA = "nuvem/conta"
    const val ENTRAR = "nuvem/entrar"
}

/** Rota da tela de Segurança e backup (US8). */
const val ROTA_SEGURANCA = "seguranca"

/** Rota da sincronização por arquivo (spec 002). */
const val ROTA_SINCRONIZACAO = "sincronizacao"

/** Rota da tela Sobre. */
const val ROTA_SOBRE = "sobre"

/** Rota do formulário de lançamento: novo, edição (`id`) ou duplicação (`duplicarDe`). */
object RotaFormulario {
    const val BASE = "lancamento"
    const val ARG_ID = "id"
    const val ARG_DUPLICAR = "duplicarDe"
    const val PADRAO = "$BASE?$ARG_ID={$ARG_ID}&$ARG_DUPLICAR={$ARG_DUPLICAR}"

    fun novo() = BASE

    fun editar(id: String) = "$BASE?$ARG_ID=$id"

    fun duplicar(id: String) = "$BASE?$ARG_DUPLICAR=$id"
}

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
    val naRaiz = Destino.entries.any { it.rota == rotaAtual }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (naRaiz) {
                BarraNavegacao(rotaAtual) { d -> irPara(navController, d) }
            }
        },
        floatingActionButton = {
            if (naRaiz && rotaAtual != Destino.MAIS.rota) {
                val rotuloNovo = stringResource(R.string.novo_lancamento)
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate(RotaFormulario.novo()) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(rotuloNovo) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    // O Material não expõe o texto do botão estendido à acessibilidade: descrição explícita (TalkBack).
                    modifier = Modifier.semantics { contentDescription = rotuloNovo }.testTag(TAG_NOVO_LANCAMENTO),
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Destino.VISAO_GERAL.rota,
            modifier = Modifier.padding(padding),
        ) {
            composable(Destino.VISAO_GERAL.rota) { VisaoGeralScreen() }
            composable(Destino.LANCAMENTOS.rota) {
                LancamentosScreen(
                    onExcluido = { excluidos ->
                        escopo.launch {
                            // O "Desfazer" não espera na fila atrás de outra mensagem (ex.: "Lançamento salvo").
                            snackbar.currentSnackbarData?.dismiss()
                            // SnackbarDuration.Long mantém o "Desfazer" visível por pelo menos 5 s (FR-003).
                            val r =
                                snackbar.showSnackbar(
                                    message = recursos.getString(R.string.excluido),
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
            composable(Destino.CONTAS.rota) {
                ContasScreen(
                    onAbrirLancamentos = { irPara(navController, Destino.LANCAMENTOS) },
                    onEditarConta = { navController.navigate(RotaCadastros.conta(it)) },
                )
            }
            composable(
                route = RotaCadastros.CONTA,
                arguments =
                    listOf(
                        navArgument(ContaEditViewModel.ARG_ID) {
                            type = NavType.StringType
                            nullable = true
                        },
                    ),
            ) { ContaEditScreen(onConcluir = { navController.popBackStack() }) }
            composable(RotaCadastros.CATEGORIAS) { CategoriasEditScreen(onVoltar = { navController.popBackStack() }) }
            composable(RotaCadastros.GRUPOS) { GruposEditScreen(onVoltar = { navController.popBackStack() }) }
            composable(Destino.CATEGORIAS.rota) {
                CategoriasScreen(
                    onAbrirCategoria = { navController.navigate(RotaRegra.detalhe(it)) },
                    onAjustarMetas = { navController.navigate(RotaRegra.METAS) },
                )
            }
            composable(
                route = RotaRegra.DETALHE,
                arguments = listOf(navArgument(DetalheCategoriaViewModel.ARG_ID) { type = NavType.StringType }),
            ) { DetalheCategoriaScreen(onVoltar = { navController.popBackStack() }) }
            composable(RotaRegra.METAS) { MetasScreen(onConcluir = { navController.popBackStack() }) }
            composable(Destino.MAIS.rota) {
                val mais: MaisViewModel = hiltViewModel()
                MaisScreen(
                    AcoesMais(
                        onImportar = { navController.navigate(ROTA_IMPORTAR) },
                        onExportar = {
                            mais.pedirExportacao()
                            irPara(navController, Destino.LANCAMENTOS)
                        },
                        onCategorias = { navController.navigate(RotaCadastros.CATEGORIAS) },
                        onGrupos = { navController.navigate(RotaCadastros.GRUPOS) },
                        onMetas = { navController.navigate(RotaRegra.METAS) },
                        onConta = { navController.navigate(if (mais.contaSupabase) RotaConta.CONTA else ROTA_SINCRONIZACAO) },
                        onSeguranca = { navController.navigate(ROTA_SEGURANCA) },
                        onSobre = { navController.navigate(ROTA_SOBRE) },
                    ),
                )
            }
            composable(ROTA_SEGURANCA) { SegurancaScreen(onVoltar = { navController.popBackStack() }) }
            composable(ROTA_SINCRONIZACAO) { SincronizacaoScreen(onVoltar = { navController.popBackStack() }) }
            composable(ROTA_SOBRE) { SobreScreen(BuildConfig.VERSION_NAME, onVoltar = { navController.popBackStack() }) }
            composable(RotaConta.CONTA) {
                ContaSincronizacaoScreen(
                    onEntrar = { navController.navigate(RotaConta.ENTRAR) },
                    onVoltar = { navController.popBackStack() },
                )
            }
            composable(RotaConta.ENTRAR) {
                EntrarScreen(onConcluido = { navController.popBackStack() }, onVoltar = { navController.popBackStack() })
            }
            composable(ROTA_IMPORTAR) { ImportarScreen(onVoltar = { navController.popBackStack() }) }
            composable(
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

/** Navega para um destino da barra inferior, preservando o estado das outras abas. */
private fun irPara(
    navController: NavHostController,
    destino: Destino,
) {
    navController.navigate(destino.rota) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Barra inferior com os 5 destinos principais (FR-038). */
@Composable
fun BarraNavegacao(
    rotaAtual: String?,
    onDestino: (Destino) -> Unit,
) {
    NavigationBar {
        Destino.entries.forEach { d ->
            NavigationBarItem(
                selected = rotaAtual == d.rota,
                onClick = { onDestino(d) },
                icon = { Icon(d.icone, contentDescription = null) },
                label = {
                    // Com fonte ampliada (FR-037) o rótulo encolhe até caber, sem cortar no meio da palavra.
                    Text(
                        stringResource(d.rotulo),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false,
                        // O mínimo também é multiplicado pela escala da fonte do sistema; 4sp cabe em 200%.
                        autoSize = TextAutoSize.StepBased(minFontSize = 4.sp, maxFontSize = 11.sp),
                    )
                },
            )
        }
    }
}
