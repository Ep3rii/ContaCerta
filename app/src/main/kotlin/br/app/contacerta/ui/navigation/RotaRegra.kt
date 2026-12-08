package br.app.contacerta.ui.navigation

import br.app.contacerta.ui.categorias.DetalheCategoriaViewModel

/** Rotas da regra 50/30/20 (US6). */
object RotaRegra {
    const val DETALHE = "detalhe-categoria/{${DetalheCategoriaViewModel.ARG_ID}}"
    const val METAS = "metas"

    fun detalhe(categoriaId: String): String = "detalhe-categoria/$categoriaId"
}
