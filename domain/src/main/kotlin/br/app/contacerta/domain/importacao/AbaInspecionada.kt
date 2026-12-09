package br.app.contacerta.domain.importacao

/**
 * O começo de uma aba, para a tela "Ajuste as colunas" (spec 010): as primeiras [linhas] como texto, o mapeamento
 * [sugerido] e a [duvida], se houver.
 */
data class AbaInspecionada(
    val nome: String,
    val linhas: List<List<String>>,
    val sugerido: MapeamentoManual,
    val duvida: DuvidaDaAba?,
) {
    /** Quantidade de colunas da aba (a linha mais larga do começo). */
    val largura: Int get() = linhas.maxOfOrNull { it.size } ?: 0

    /** Título de cada coluna com o [mapeamento]: o texto do cabeçalho ou, sem ele, "Coluna A", "Coluna B"… */
    fun titulos(mapeamento: MapeamentoManual): List<String> {
        val cabecalho = mapeamento.linhaCabecalho?.let { linhas.getOrNull(it) }.orEmpty()
        return (0 until largura).map { i -> cabecalho.getOrNull(i)?.takeIf { it.isNotBlank() } ?: "Coluna ${letra(i)}" }
    }

    /** Até três exemplos não vazios da [coluna], tirados das linhas de dados. */
    fun amostras(
        mapeamento: MapeamentoManual,
        coluna: Int,
    ): List<String> =
        linhas
            .drop(mapeamento.primeiraLinhaDeDados)
            .mapNotNull { it.getOrNull(coluna)?.takeIf(String::isNotBlank) }
            .take(EXEMPLOS)

    /** `true` se a coluna de data tem datas como 03/10/2026, em que dia e mês podem estar em qualquer ordem. */
    fun datasAmbiguas(mapeamento: MapeamentoManual): Boolean {
        val coluna = mapeamento.colunas.entries.firstOrNull { it.value == CampoPlanilha.DATA }?.key ?: return false
        return linhas.drop(mapeamento.primeiraLinhaDeDados).any { numerica.containsMatchIn(it.getOrNull(coluna).orEmpty()) }
    }

    /** Chave para guardar o ajuste: os títulos normalizados; `null` sem cabeçalho (não há como reconhecer de novo). */
    fun assinatura(mapeamento: MapeamentoManual): String? {
        val cabecalho = mapeamento.linhaCabecalho?.let { linhas.getOrNull(it) } ?: return null
        return cabecalho.joinToString("|") { MapeamentoColunas.normalizarCabecalho(it) }
    }

    private companion object {
        const val EXEMPLOS = 3
        const val LETRAS = 26
        val numerica = Regex("""^\s*\d{1,2}[/.-]\d{1,2}[/.-]\d{2,4}""")

        fun letra(i: Int): String = if (i < LETRAS) ('A' + i).toString() else letra(i / LETRAS - 1) + ('A' + i % LETRAS)
    }
}
