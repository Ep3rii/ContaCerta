package br.app.contacerta.ui.navigation

import br.app.contacerta.ui.cadastros.ContaEditViewModel

/** Rotas da gestão de cadastros (US5). */
object RotaCadastros {
    const val CONTA = "conta?${ContaEditViewModel.ARG_ID}={${ContaEditViewModel.ARG_ID}}"

    // Prefixo próprio: "categorias" já é a rota da aba 50/30/20 da barra inferior.
    const val CATEGORIAS = "cadastros/categorias"
    const val GRUPOS = "cadastros/grupos"

    fun conta(id: String?): String = if (id == null) "conta" else "conta?${ContaEditViewModel.ARG_ID}=$id"
}
