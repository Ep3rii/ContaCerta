package br.app.contacerta.domain.importacao

import kotlinx.datetime.LocalDate

/**
 * Conteúdo de uma célula lida de uma planilha (.xlsx, .xls ou .csv), já sem formatação de exibição.
 * Os leitores de `:data` produzem células; as regras de importação (I1, I2) as interpretam.
 */
sealed interface Celula {
    /** Célula sem conteúdo. */
    data object Vazia : Celula

    /** Texto como digitado (strings do Excel e todos os campos de CSV). */
    data class Texto(
        val valor: String,
    ) : Celula

    /** Número da célula, sem formatação. Também é como chegam datas sem estilo de data (serial do Excel). */
    data class Numero(
        val valor: Double,
    ) : Celula

    /** Célula com estilo de data, já convertida para data de calendário (sem fuso). */
    data class Data(
        val valor: LocalDate,
    ) : Celula
}
