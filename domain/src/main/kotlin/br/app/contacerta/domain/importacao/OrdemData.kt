package br.app.contacerta.domain.importacao

/** Ordem de dia e mês nas datas numéricas da planilha: 10/03/2026 (Brasil) ou 03/10/2026 (Estados Unidos). */
enum class OrdemData {
    DIA_MES,
    MES_DIA,
    ;

    companion object {
        private val numerica = Regex("""^\s*(\d{1,2})[/.-](\d{1,2})[/.-]\d{2,4}""")
        private const val MAIOR_MES = 12

        /**
         * Decide pela amostra de [textos]: um primeiro número acima de 12 só pode ser o dia, e um segundo acima de 12 só
         * pode ser o dia também. Sem nenhuma pista, vale o idioma do cabeçalho ([ingles] = mês primeiro).
         */
        fun detectar(
            textos: List<String>,
            ingles: Boolean,
        ): OrdemData {
            val pares = textos.mapNotNull { numerica.find(it)?.destructured?.let { (a, b) -> a.toInt() to b.toInt() } }
            return when {
                pares.any { it.first > MAIOR_MES } -> DIA_MES
                pares.any { it.second > MAIOR_MES } -> MES_DIA
                ingles -> MES_DIA
                else -> DIA_MES
            }
        }
    }
}
