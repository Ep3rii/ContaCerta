package br.app.contacerta.ui.navigation

import br.app.contacerta.domain.model.TipoLancamento

/** Rota do formulário de lançamento: novo (com `tipo` opcional), edição (`id`) ou duplicação (`duplicarDe`). */
object RotaFormulario {
    const val BASE = "lancamento"
    const val ARG_ID = "id"
    const val ARG_DUPLICAR = "duplicarDe"
    const val ARG_TIPO = "tipo"
    const val PADRAO = "$BASE?$ARG_ID={$ARG_ID}&$ARG_DUPLICAR={$ARG_DUPLICAR}&$ARG_TIPO={$ARG_TIPO}"

    fun novo(tipo: TipoLancamento? = null): String = if (tipo == null) BASE else "$BASE?$ARG_TIPO=${tipo.name}"

    fun editar(id: String): String = "$BASE?$ARG_ID=$id"

    fun duplicar(id: String): String = "$BASE?$ARG_DUPLICAR=$id"
}
