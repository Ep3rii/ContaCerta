package br.app.contacerta.ui.lancamentos

import br.app.contacerta.domain.model.Id
import kotlinx.datetime.minus

/** Eventos de uma só vez para a tela. */
sealed interface EventoForm {
    /** Gravado; [desfazer] é o lançamento novo que o aviso pode desfazer (spec 019, O5). */
    data class Salvo(
        val desfazer: Id? = null,
    ) : EventoForm
}
