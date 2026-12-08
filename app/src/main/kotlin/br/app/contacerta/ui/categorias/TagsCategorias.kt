package br.app.contacerta.ui.categorias

import br.app.contacerta.domain.model.FaixaRegra
import br.app.contacerta.domain.model.Id

/** Identificadores da aba 50/30/20 para testes de UI. */
object TagsCategorias {
    const val REGRA = "regra_503020"
    const val SEM_RECEITAS = "regra_sem_receitas"
    const val ALERTAS = "alertas"
    const val AJUSTAR_METAS = "regra_ajustar_metas"
    const val GUARDAR = "regra_guardar"

    fun faixa(f: FaixaRegra): String = "regra_faixa_${f.name}"

    fun categoria(id: Id?): String = "despesa_categoria_$id"
}
