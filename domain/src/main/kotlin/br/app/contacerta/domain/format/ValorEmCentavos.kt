package br.app.contacerta.domain.format

import br.app.contacerta.domain.model.Money

/**
 * Valor digitado a partir dos centavos (spec 015, C1), como nos apps de banco: "4" é R$ 0,04, "45" é R$ 0,45 e "4590"
 * é R$ 45,90. O campo guarda só os dígitos (e o "-", quando aceita negativo); o formulário continua recebendo o texto
 * em reais ("45,90"), que a validação já entende.
 */
object ValorEmCentavos {
    /** 11 dígitos: até R$ 999.999.999,99, o maior valor que a validação aceita. */
    const val MAX_DIGITOS = 11

    /** Só os dígitos, sem zeros à esquerda e no máximo [MAX_DIGITOS]; com [permiteNegativo], o "-" do início fica. */
    fun limpar(
        entrada: String,
        permiteNegativo: Boolean,
    ): String {
        val sinal = if (permiteNegativo && entrada.trimStart().startsWith("-")) "-" else ""
        return sinal + entrada.filter(Char::isDigit).trimStart('0').take(MAX_DIGITOS)
    }

    /** Dígitos digitados → texto em reais: "4590" → "45,90"; vazio continua vazio. */
    fun texto(digitos: String): String {
        val negativo = digitos.startsWith("-")
        val centavos = digitos.filter(Char::isDigit).toLongOrNull() ?: return if (negativo) "-" else ""
        val valor = MoedaBr.formatarSemSimbolo(Money(centavos))
        return if (negativo) "-$valor" else valor
    }

    /** Texto em reais → dígitos do campo: "487,30" → "48730"; zero ou ilegível vira vazio. */
    fun digitos(texto: String): String {
        val negativo = texto.trimStart().startsWith("-")
        val valor = MoedaBr.interpretar(texto.trimStart().removePrefix("-"))?.cents?.takeIf { it > 0 } ?: return ""
        return if (negativo) "-$valor" else valor.toString()
    }
}
