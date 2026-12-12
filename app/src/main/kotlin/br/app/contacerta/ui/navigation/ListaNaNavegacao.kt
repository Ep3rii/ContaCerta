package br.app.contacerta.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.navigation.NavHostController
import br.app.contacerta.R
import br.app.contacerta.ui.lancamentos.LancamentosScreen

/**
 * A lista de lançamentos ligada à navegação, usada na aba Lançamentos e no extrato de um banco (spec 019). A exclusão
 * mostra o "Desfazer" pelos [avisos], que sobrevivem à troca de tela (FR-003).
 */
@Composable
internal fun ListaNaNavegacao(
    nav: NavHostController,
    avisos: Avisos,
    globais: AcoesGlobaisViewModel,
    onVoltar: (() -> Unit)?,
) {
    val recursos = LocalResources.current
    LancamentosScreen(
        onExcluido = { excluidos ->
            val mensagem = if (excluidos.any { it.repetirDia != null }) R.string.excluido_repeticao else R.string.excluido
            avisos.comAcao(recursos.getString(mensagem), recursos.getString(R.string.desfazer)) { globais.desfazer(excluidos) }
        },
        onFalha = { avisos.mostrar(recursos.getString(R.string.erro_exclusao)) },
        onNovo = { nav.navigate(RotaFormulario.novo()) },
        onEditar = { nav.navigate(RotaFormulario.editar(it)) },
        onDuplicar = { nav.navigate(RotaFormulario.duplicar(it)) },
        onVoltar = onVoltar,
        onMensagem = avisos::mostrar,
    )
}
