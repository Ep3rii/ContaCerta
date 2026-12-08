package br.app.contacerta.ui.lancamentos

import kotlinx.datetime.minus

/** Eventos de uma só vez para a tela. */
sealed interface EventoForm {
    data object Salvo : EventoForm
}
