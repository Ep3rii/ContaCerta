package br.app.contacerta.ui.visaogeral

import androidx.compose.runtime.Composable
import br.app.contacerta.domain.model.Id
import br.app.contacerta.ui.categorias.CategoriasScreen
import br.app.contacerta.ui.components.FaixaDeVistas

/** O que a aba Relatórios abre a partir da regra 50/30/20. */
data class AcoesRelatorios(
    val onAbrirCategoria: (Id) -> Unit = {},
    val onAjustarMetas: () -> Unit = {},
    val onGuardar: () -> Unit = {},
    val onMensagem: (String) -> Unit = {},
)

/**
 * Aba Relatórios (spec 019, O2): a visão geral e a regra 50/30/20, que antes tinha aba própria, com a faixa logo abaixo
 * do período para trocar entre as duas. As duas usam o período do app.
 */
@Composable
fun RelatoriosScreen(
    vista: VistaRelatorio,
    onVista: (VistaRelatorio) -> Unit,
    acoes: AcoesRelatorios,
) {
    val faixa: @Composable () -> Unit = { FaixaDeVistas(vista, onVista) }
    when (vista) {
        VistaRelatorio.REGRA -> CategoriasScreen(acoes.onAbrirCategoria, acoes.onAjustarMetas, acoes.onGuardar, faixa)
        VistaRelatorio.VISAO_GERAL -> VisaoGeralScreen(acoes.onAbrirCategoria, acoes.onMensagem, faixa)
    }
}
