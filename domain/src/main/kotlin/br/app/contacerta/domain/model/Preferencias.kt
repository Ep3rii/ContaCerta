package br.app.contacerta.domain.model

import kotlinx.datetime.LocalDate

/** Tema da interface (data-model.md `Preferências.tema`). */
enum class Tema { SISTEMA, CLARO, ESCURO }

/**
 * Preferências deste aparelho, nunca sincronizadas (data-model.md › Preferências).
 * [periodoMes] 0 = todos, 1–12; [periodoAno] 0 = todos. [periodoInicio] só existe quando o período é
 * uma semana e, com [periodoFim], quando são datas escolhidas (spec 003).
 */
data class Preferencias(
    val periodoMes: Int = 0,
    val periodoAno: Int = 0,
    val periodoInicio: LocalDate? = null,
    val periodoFim: LocalDate? = null,
    val tema: Tema = Tema.SISTEMA,
    val bloqueioAtivo: Boolean = false,
    val tempoBloqueioS: Int = TEMPO_BLOQUEIO_PADRAO_S,
    val ocultarValores: Boolean = false,
    val deviceId: String = "",
    val primeiraAberturaConcluida: Boolean = false,
) {
    companion object {
        const val TEMPO_BLOQUEIO_PADRAO_S = 60
        val TEMPOS_BLOQUEIO_S = listOf(0, 30, 60, 300, 900)
    }
}
