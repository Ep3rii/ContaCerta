package br.app.contacerta.ui.navigation

import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import br.app.contacerta.BuildConfig
import br.app.contacerta.R
import br.app.contacerta.ui.cadastros.CategoriasEditScreen
import br.app.contacerta.ui.cadastros.ContaEditScreen
import br.app.contacerta.ui.cadastros.ContaEditViewModel
import br.app.contacerta.ui.categorias.DetalheCategoriaScreen
import br.app.contacerta.ui.categorias.DetalheCategoriaViewModel
import br.app.contacerta.ui.contas.MovimentoContasScreen
import br.app.contacerta.ui.faturas.FaturasScreen
import br.app.contacerta.ui.importar.ImportarScreen
import br.app.contacerta.ui.lancamentos.LancamentoFormScreen
import br.app.contacerta.ui.lancamentos.LancamentosViewModel
import br.app.contacerta.ui.mais.AcoesMais
import br.app.contacerta.ui.mais.MaisScreen
import br.app.contacerta.ui.mais.MaisViewModel
import br.app.contacerta.ui.mais.MetasScreen
import br.app.contacerta.ui.mais.SobreScreen
import br.app.contacerta.ui.seguranca.SegurancaScreen
import br.app.contacerta.ui.sincronizacao.SincronizacaoScreen

/** Telas que abrem sobre as abas: extrato, faturas, cadastros, regra, menu ≡ e formulário de lançamento. */
internal fun NavGraphBuilder.rotasDeApoio(
    nav: NavHostController,
    avisos: Avisos,
    globais: AcoesGlobaisViewModel,
) {
    tela(RotaExtrato.ROTA, arguments = listOf(navArgument(LancamentosViewModel.ARG_CONTA) { type = NavType.StringType })) {
        ListaNaNavegacao(nav, avisos, globais, onVoltar = { nav.popBackStack() })
    }
    tela(RotaFaturas.ROTA, arguments = listOf(navArgument(RotaFaturas.ARG_ID) { type = NavType.StringType })) {
        FaturasScreen(onVoltar = { nav.popBackStack() })
    }
    tela(ROTA_MOVIMENTO) {
        MovimentoContasScreen(onVoltar = { nav.popBackStack() }, onAbrirLancamentos = { nav.abrir(RotaExtrato.de(it)) })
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
    ) { ContaEditScreen(onConcluir = { nav.popBackStack() }) }
    tela(RotaCadastros.CATEGORIAS) { CategoriasEditScreen(onVoltar = { nav.popBackStack() }) }
    tela(
        route = RotaRegra.DETALHE,
        arguments = listOf(navArgument(DetalheCategoriaViewModel.ARG_ID) { type = NavType.StringType }),
    ) { DetalheCategoriaScreen(onVoltar = { nav.popBackStack() }) }
    tela(RotaRegra.METAS) { MetasScreen(onConcluir = { nav.popBackStack() }) }
    tela(ROTA_MAIS) {
        val mais: MaisViewModel = hiltViewModel()
        MaisScreen(
            AcoesMais(
                onImportar = { nav.navigate(ROTA_IMPORTAR) },
                onExportar = {
                    // A aba Lançamentos abre com o menu "Exportar" aberto.
                    mais.pedirExportacao()
                    irPara(nav, Destino.LANCAMENTOS)
                },
                onCategorias = { nav.navigate(RotaCadastros.CATEGORIAS) },
                onMetas = { nav.navigate(RotaRegra.METAS) },
                onConta = { nav.navigate(ROTA_SINCRONIZACAO) },
                onSeguranca = { nav.navigate(ROTA_SEGURANCA) },
                onSobre = { nav.navigate(ROTA_SOBRE) },
            ),
            onVoltar = { nav.popBackStack() },
        )
    }
    tela(ROTA_SEGURANCA) { SegurancaScreen(onVoltar = { nav.popBackStack() }) }
    tela(ROTA_SINCRONIZACAO) { SincronizacaoScreen(onVoltar = { nav.popBackStack() }) }
    tela(ROTA_SOBRE) { SobreScreen(BuildConfig.VERSION_NAME, onVoltar = { nav.popBackStack() }) }
    tela(ROTA_IMPORTAR) { ImportarScreen(onVoltar = { nav.popBackStack() }) }
    rotaDoFormulario(nav, avisos, globais)
}

/** Formulário de lançamento: ao salvar um lançamento novo e simples, o aviso oferece "Desfazer" (spec 019, O5). */
private fun NavGraphBuilder.rotaDoFormulario(
    nav: NavHostController,
    avisos: Avisos,
    globais: AcoesGlobaisViewModel,
) {
    tela(
        route = RotaFormulario.PADRAO,
        arguments =
            listOf(RotaFormulario.ARG_ID, RotaFormulario.ARG_DUPLICAR, RotaFormulario.ARG_TIPO).map { nome ->
                navArgument(nome) {
                    type = NavType.StringType
                    nullable = true
                }
            },
    ) { entrada ->
        val recursos = LocalResources.current
        LancamentoFormScreen(onConcluir = { mensagem, desfazer ->
            // Evita um segundo pop (toque duplo, ou Voltar junto com Salvar) que esvaziaria a pilha.
            if (entrada.lifecycle.currentState == Lifecycle.State.RESUMED) {
                nav.popBackStack()
                when {
                    mensagem == null -> Unit
                    desfazer == null -> avisos.mostrar(mensagem)
                    else -> avisos.comAcao(mensagem, recursos.getString(R.string.desfazer)) { globais.desfazerCriacao(desfazer) }
                }
            }
        })
    }
}
