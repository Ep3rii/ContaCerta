package br.app.contacerta.domain.calc

import kotlinx.datetime.LocalDate

/**
 * Datas marcadas no calendário. Sem [intervalo], cada toque troca a data. Com [intervalo] (spec 020), há dois campos,
 * De e Até, e [editandoFim] diz qual recebe o próximo toque: o primeiro toque marca o De e passa o destaque para o Até;
 * com o Até em destaque, cada toque corrige o fim, e um dia antes do De vira o novo começo.
 */
data class SelecaoDeDatas(
    val inicio: LocalDate?,
    val fim: LocalDate?,
    val intervalo: Boolean,
    val editandoFim: Boolean = false,
) {
    /** Seleção depois de tocar em [dia]. */
    fun tocar(dia: LocalDate): SelecaoDeDatas =
        when {
            !intervalo -> copy(inicio = dia, fim = dia)
            inicio == null || !editandoFim -> copy(inicio = dia, fim = fim?.takeIf { it >= dia }, editandoFim = true)
            dia < inicio -> copy(inicio = dia)
            else -> copy(fim = dia)
        }

    /** O próximo toque corrige o De. */
    fun editarInicio(): SelecaoDeDatas = copy(editandoFim = false)

    /** O próximo toque corrige o Até; sem o De, ele vem primeiro. */
    fun editarFim(): SelecaoDeDatas = copy(editandoFim = inicio != null)

    /** Datas escolhidas, só com as duas pontas; numa data única, aquele dia. `null` enquanto falta uma delas. */
    fun datas(): ClosedRange<LocalDate>? = if (inicio != null && fim != null) inicio..fim else null

    /** `true` se [dia] está entre o início e o fim, sem contar as pontas. */
    fun noMeio(dia: LocalDate): Boolean = inicio != null && fim != null && dia > inicio && dia < fim

    /** `true` se [dia] é o início ou o fim. */
    fun marcado(dia: LocalDate): Boolean = dia == inicio || dia == fim
}
