package br.app.contacerta.ui.contas

import br.app.contacerta.domain.model.Id

/** Identificadores do modo "Reordenar contas" para testes de UI. */
object TagsReordenar {
    const val CONCLUIR = "reordenar_concluir"
    const val CANCELAR = "reordenar_cancelar"

    fun alca(id: Id): String = "reordenar_alca_$id"

    fun subir(id: Id): String = "reordenar_subir_$id"

    fun descer(id: Id): String = "reordenar_descer_$id"
}
