package br.app.contacerta.domain.importacao

/** Sentido de um valor dito por uma coluna de tipo (D/C, Débito/Crédito, Debit/Credit…) ou por um sufixo D/C. */
enum class SentidoDoValor {
    ENTRADA,
    SAIDA,
    ;

    /** O outro sentido. */
    val oposto: SentidoDoValor get() = if (this == ENTRADA) SAIDA else ENTRADA

    companion object {
        private val saidas = setOf("d", "deb", "debito", "debit", "dr", "saida", "despesa", "expense", "withdrawal", "out")
        private val entradas = setOf("c", "cred", "credito", "credit", "cr", "entrada", "receita", "income", "deposit", "in")

        /** Sentido do [texto] da coluna de tipo, ou `null` se não disser. */
        fun de(texto: String): SentidoDoValor? {
            val t = MapeamentoColunas.normalizarCabecalho(texto)
            return when (t) {
                in saidas -> SAIDA
                in entradas -> ENTRADA
                else -> null
            }
        }
    }
}
