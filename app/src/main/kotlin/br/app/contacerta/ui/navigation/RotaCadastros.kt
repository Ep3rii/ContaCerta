package br.app.contacerta.ui.navigation

import br.app.contacerta.ui.cadastros.ContaEditViewModel

/** Rotas da gestão de cadastros (US5). */
object RotaCadastros {
    const val CONTA = "conta?${ContaEditViewModel.ARG_ID}={${ContaEditViewModel.ARG_ID}}"

    // Prefixo próprio, para não confundir com as outras telas de categorias.
    const val CATEGORIAS = "cadastros/categorias"

    fun conta(id: String?): String = if (id == null) "conta" else "conta?${ContaEditViewModel.ARG_ID}=$id"
}
