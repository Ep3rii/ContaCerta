package br.app.contacerta.ui.lancamentos

import kotlinx.datetime.LocalDate

/** Elemento da lista paginada: cabeçalho de dia (US3-6) ou lançamento. */
sealed interface LinhaLista {
    data class Cabecalho(
        val data: LocalDate,
    ) : LinhaLista

    data class Item(
        val item: ItemLancamento,
    ) : LinhaLista
}
