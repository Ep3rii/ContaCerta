package br.app.contacerta.domain.format

import br.app.contacerta.domain.model.Money
import java.math.BigDecimal
import java.math.RoundingMode

/** Formatação e interpretação de valores em reais no padrão pt-BR (FR-005, contracts/file-formats.md). */
object MoedaBr {
    private const val CENTAVOS_POR_REAL = 100L
    private const val DIGITOS_MILHAR = 3
    private val regexDecimalComPonto = Regex("""^\d+\.\d{1,2}$""")

    /** `1234,56` ou `1.234,56` (pontos só como separador de milhar, em grupos de 3). */
    private val regexVirgulaDecimal = Regex("""^(\d+|\d{1,3}(\.\d{3})+),\d+$""")

    /** `1234` ou `1.234.567`. */
    private val regexInteiro = Regex("""^(\d+|\d{1,3}(\.\d{3})+)$""")
    private val LIMITE_LONG = BigDecimal.valueOf(Long.MAX_VALUE)

    /** `R$ 1.234,56`; negativos como `−R$ 1.234,56`. */
    fun formatar(valor: Money): String {
        // Sinal de menos tipográfico (U+2212), o mesmo dos valores de saída nas listas.
        val sinal = if (valor.isNegative) "−" else ""
        return "${sinal}R$ ${formatarAbsoluto(valor, milhar = true)}"
    }

    /** `1234,56`: sem símbolo e sem separador de milhar (exportação CSV). */
    fun formatarSemSimbolo(valor: Money): String {
        val sinal = if (valor.isNegative) "-" else ""
        return sinal + formatarAbsoluto(valor, milhar = false)
    }

    private fun formatarAbsoluto(
        valor: Money,
        milhar: Boolean,
    ): String {
        val abs = if (valor.cents == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(valor.cents)
        val reais = (abs / CENTAVOS_POR_REAL).toString()
        val centavos = (abs % CENTAVOS_POR_REAL).toString().padStart(2, '0')
        val parteInteira = if (milhar) reais.reversed().chunked(DIGITOS_MILHAR).joinToString(".").reversed() else reais
        return "$parteInteira,$centavos"
    }

    /**
     * Interpreta textos como `R$ 1.234,56`, `1234,56`, `1234.56`, `1.234`, `-487,30` e `(487,30)`.
     * Mais de duas casas decimais são arredondadas com HALF_UP. Retorna `null` se o texto não for um valor
     * em formato brasileiro inequívoco (ex.: `1,234.56` ou `1.2,5` são recusados).
     * Valores que não cabem em `Long` são saturados em `Long.MAX_VALUE` centavos — sempre acima do limite
     * de um lançamento, para que a validação mostre "valor acima do limite" em vez de falhar.
     * O sinal é preservado; quem chama decide se usa o valor absoluto (importação).
     */
    fun interpretar(texto: String): Money? {
        var s = texto.replace('\u00a0', ' ').trim()
        if (s.isEmpty()) return null
        var negativo = false
        if (s.startsWith("(") && s.endsWith(")")) {
            negativo = true
            s = s.substring(1, s.length - 1).trim()
        }
        if (s.startsWith("-")) {
            negativo = !negativo
            s = s.substring(1).trim()
        }
        s = s.removePrefix("R$").replace(" ", "")
        if (s.startsWith("-")) {
            negativo = !negativo
            s = s.substring(1)
        }
        val normalizado =
            when {
                regexVirgulaDecimal.matches(s) -> s.replace(".", "").replace(',', '.')
                regexDecimalComPonto.matches(s) -> s
                regexInteiro.matches(s) -> s.replace(".", "")
                else -> return null
            }
        val cents = paraCentavos(BigDecimal(normalizado))
        return Money(if (negativo) -cents else cents)
    }

    /**
     * Converte um número de célula do Excel para centavos sem multiplicar `double` (research R2).
     * Retorna `null` para NaN ou infinito.
     */
    fun deNumeroExcel(numero: Double): Money? {
        if (!numero.isFinite()) return null
        val bd = BigDecimal(numero.toString())
        val cents = paraCentavos(bd.abs())
        return Money(if (bd.signum() < 0) -cents else cents)
    }

    private fun paraCentavos(valor: BigDecimal): Long {
        val centavos = valor.setScale(2, RoundingMode.HALF_UP).movePointRight(2)
        return if (centavos > LIMITE_LONG) Long.MAX_VALUE else centavos.longValueExact()
    }
}
