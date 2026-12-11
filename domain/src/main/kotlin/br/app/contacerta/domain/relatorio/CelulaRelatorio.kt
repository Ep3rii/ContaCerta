package br.app.contacerta.domain.relatorio

import br.app.contacerta.domain.model.Money
import kotlinx.datetime.LocalDate

/** Uma célula de tabela do relatório exportado: texto, valor em reais ou data. */
sealed interface CelulaRelatorio {
    data class Texto(
        val texto: String,
    ) : CelulaRelatorio

    data class Valor(
        val valor: Money,
    ) : CelulaRelatorio

    data class Data(
        val data: LocalDate,
    ) : CelulaRelatorio
}
