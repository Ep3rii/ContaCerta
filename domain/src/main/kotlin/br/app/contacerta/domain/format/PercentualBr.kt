package br.app.contacerta.domain.format

import br.app.contacerta.domain.model.Money
import java.math.BigDecimal
import java.math.RoundingMode

/** Percentuais em pt-BR com no máximo uma casa decimal, como o protótipo ("20%", "12,3%"). */
object PercentualBr {
    private const val BASIS_POINTS = 10_000L
    private const val PERMIL = 1_000L
    private const val DEZ = 10L
    private const val MENOS_QUE_UM_DECIMO = "<0,1%"

    /** [parte] / [total] em pontos-base (1% = 100), arredondado HALF_UP; 0 se [total] for zero. */
    fun basisPoints(
        parte: Money,
        total: Money,
    ): Long = dividir(parte, total, BASIS_POINTS)

    /** [parte] / [total] como texto pt-BR com até uma casa decimal, arredondado HALF_UP ("12,3%"); "0%" se [total] ou [parte]
     * for zero e "<0,1%" para uma parte que some no arredondamento. */
    fun formatar(
        parte: Money,
        total: Money,
    ): String {
        val permil = dividir(parte, total, PERMIL)
        // Uma parte que existe, mas some no arredondamento, não aparece como "0%".
        if (permil == 0L && !parte.isZero && !total.isZero) return MENOS_QUE_UM_DECIMO
        val inteiro = permil / DEZ
        val decimal = kotlin.math.abs(permil % DEZ)
        return if (decimal == 0L) "$inteiro%" else "$inteiro,$decimal%"
    }

    private fun dividir(
        parte: Money,
        total: Money,
        escala: Long,
    ): Long {
        if (total.isZero) return 0
        return BigDecimal
            .valueOf(parte.cents)
            .multiply(BigDecimal.valueOf(escala))
            .divide(BigDecimal.valueOf(total.cents), 0, RoundingMode.HALF_UP)
            .longValueExact()
    }
}
