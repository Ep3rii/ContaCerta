package br.app.contacerta.domain.calc

import br.app.contacerta.domain.format.DataBr
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

/** Textos de cada barra do gráfico, em português. */
internal object RotuloBarra {
    private val DIAS_DA_SEMANA = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
    private const val DIAS_POR_NOME = 7
    private const val LETRAS_DO_MES = 3

    /** Texto curto, embaixo da barra. Até 7 dias, o dia da semana; depois, o número do dia. */
    fun curto(
        inicio: LocalDate,
        agrupamento: Agrupamento,
        quantidade: Int,
    ): String =
        when (agrupamento) {
            Agrupamento.DIA -> if (quantidade <= DIAS_POR_NOME) DIAS_DA_SEMANA[inicio.dayOfWeek.isoDayNumber - 1] else "${inicio.day}"
            Agrupamento.SEMANA -> "${inicio.day}/${inicio.month.number}"
            Agrupamento.MES -> Periodo.MESES[inicio.month.number - 1].take(LETRAS_DO_MES)
            Agrupamento.ANO -> "${inicio.year}"
        }

    /** Texto completo, para o leitor de tela. */
    fun completo(
        inicio: LocalDate,
        fim: LocalDate,
        agrupamento: Agrupamento,
    ): String =
        when (agrupamento) {
            Agrupamento.DIA -> DataBr.formatar(inicio)
            Agrupamento.ANO -> "${inicio.year}"
            else -> Periodo.entre(inicio, fim).rotulo()
        }
}
