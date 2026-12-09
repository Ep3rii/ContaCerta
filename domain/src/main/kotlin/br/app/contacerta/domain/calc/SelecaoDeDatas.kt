package br.app.contacerta.domain.calc

import kotlinx.datetime.LocalDate

/**
 * Datas marcadas no calendário. Com [intervalo], o primeiro toque marca o início, e o segundo, o fim; um toque antes do
 * início recomeça a escolha. Sem [intervalo], cada toque troca a data.
 */
data class SelecaoDeDatas(
    val inicio: LocalDate?,
    val fim: LocalDate?,
    val intervalo: Boolean,
) {
    /** Seleção depois de tocar em [dia]. */
    fun tocar(dia: LocalDate): SelecaoDeDatas =
        when {
            !intervalo -> copy(inicio = dia, fim = dia)
            inicio == null || fim != null || dia < inicio -> copy(inicio = dia, fim = null)
            else -> copy(fim = dia)
        }

    /** Datas escolhidas; com só o início, o intervalo é aquele dia. `null` sem nenhuma data. */
    fun datas(): ClosedRange<LocalDate>? = inicio?.let { it..(fim ?: it) }

    /** `true` se [dia] está entre o início e o fim, sem contar as pontas. */
    fun noMeio(dia: LocalDate): Boolean = inicio != null && fim != null && dia > inicio && dia < fim

    /** `true` se [dia] é o início ou o fim. */
    fun marcado(dia: LocalDate): Boolean = dia == inicio || dia == fim
}
