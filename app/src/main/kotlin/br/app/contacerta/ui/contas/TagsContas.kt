package br.app.contacerta.ui.contas

import br.app.contacerta.domain.model.Id

/** Identificadores da aba Contas para testes de UI. */
object TagsContas {
    const val NOVA = "contas_nova"
    const val MOVIMENTO = "contas_movimento"
    const val TRANSFERIR = "contas_transferir"
    const val ARQUIVADAS = "contas_arquivadas"
    const val REORDENAR = "contas_reordenar"

    fun card(id: Id): String = "conta_card_$id"

    fun editar(id: Id): String = "conta_editar_$id"
}
