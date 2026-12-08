package br.app.contacerta.ui.contas

import br.app.contacerta.domain.model.Id

/** Identificadores do modo "Reordenar contas" para testes de UI. */
object TagsReordenar {
    const val CONCLUIR = "reordenar_concluir"
    const val CANCELAR = "reordenar_cancelar"

    fun alca(id: Id) = "reordenar_alca_$id"

    fun subir(id: Id) = "reordenar_subir_$id"

    fun descer(id: Id) = "reordenar_descer_$id"
}
