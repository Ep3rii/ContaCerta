package br.app.contacerta.ui.components

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

/** Instante (epoch ms) no fuso do aparelho, como `dd/MM/aaaa HH:mm`. */
fun formatarInstante(
    instante: Long,
    zona: ZoneId = ZoneId.systemDefault(),
): String = FORMATO.format(Instant.ofEpochMilli(instante).atZone(zona))
