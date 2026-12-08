package br.app.contacerta.di

import kotlinx.datetime.LocalDate

/** Data de hoje no fuso do aparelho (datas de lançamento são de calendário, sem hora). */
fun interface Hoje {
    fun data(): LocalDate
}
