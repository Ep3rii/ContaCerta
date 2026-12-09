package br.app.contacerta.ui.components

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Data de hoje no fuso do aparelho, para marcar o dia no calendário. */
internal fun hojeNoAparelho(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
