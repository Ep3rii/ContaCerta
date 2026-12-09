package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.model.Money
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Valores de planilhas em português e inglês, com sinal (spec 009): `R$ 1.234,56`, `1,234.56`, `-$45.00`, `USD 10.00`,
 * `(487,30)`, `45,00-` e `45,00 D` (débito) ou `C` (crédito). Números ambíguos como `1,234` seguem o idioma: vírgula
 * decimal em português ([ingles] = `false`), separador de milhar em inglês.
 */
object ValorFlexivel {
    private val moedaNoInicio = Regex("""^(r\$|us\$|\$|€|£|usd|brl|eur)\s*""", RegexOption.IGNORE_CASE)
    private val moedaNoFim = Regex("""\s*(r\$|usd|brl|eur|€)$""", RegexOption.IGNORE_CASE)
    private val sufixoDc = Regex("""^(.*\d)\s*([DdCc])$""")
    private val milharIngles = Regex("""^\d{1,3}(,\d{3})+(\.\d+)?$""")
    private val virgulaDecimal = Regex("""^(\d+|\d{1,3}(\.\d{3})+),\d+$""")
    private val milharBrasileiro = Regex("""^\d{1,3}(\.\d{3})+$""")
    private val pontoDecimal = Regex("""^\d+(\.\d+)?$""")
    private const val TAMANHO_MAXIMO = 24

    /** Valor do [texto] com sinal (negativo = débito), ou `null` se não for um valor. */
    fun interpretar(
        texto: String,
        ingles: Boolean,
    ): Money? {
        var s = texto.replace('\u00a0', ' ').trim()
        if (s.isEmpty() || s.length > TAMANHO_MAXIMO) return null
        var negativo = false
        if (s.startsWith("(") && s.endsWith(")")) {
            negativo = true
            s = s.substring(1, s.length - 1).trim()
        }
        if (s.endsWith("-")) {
            negativo = !negativo
            s = s.dropLast(1).trim()
        }
        sufixoDc.matchEntire(s)?.let {
            if (it.groupValues[2].equals("d", ignoreCase = true)) negativo = !negativo
            s = it.groupValues[1].trim()
        }
        repeat(2) {
            if (s.startsWith("-") || s.startsWith("+")) {
                if (s.startsWith("-")) negativo = !negativo
                s = s.substring(1).trim()
            }
            s = s.replace(moedaNoInicio, "").replace(moedaNoFim, "").trim()
        }
        val numero = numero(s.replace(" ", ""), ingles) ?: return null
        val centavos = numero.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
        return Money(if (negativo) -centavos else centavos)
    }

    private fun numero(
        s: String,
        ingles: Boolean,
    ): BigDecimal? =
        when {
            milharIngles.matches(s) && (ingles || '.' in s) -> BigDecimal(s.replace(",", ""))
            virgulaDecimal.matches(s) -> BigDecimal(s.replace(".", "").replace(',', '.'))
            milharBrasileiro.matches(s) && !ingles -> BigDecimal(s.replace(".", ""))
            pontoDecimal.matches(s) -> BigDecimal(s)
            else -> null
        }
}
