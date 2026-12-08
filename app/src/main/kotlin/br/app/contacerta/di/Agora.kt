package br.app.contacerta.di

import kotlinx.datetime.LocalDateTime

/** Data e hora locais de agora (ex.: nome sugerido do arquivo exportado). */
fun interface Agora {
    fun dataHora(): LocalDateTime
}
