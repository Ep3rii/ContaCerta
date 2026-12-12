package br.app.contacerta.domain.importacao

/**
 * Como as primeiras linhas de dados vão ficar com o ajuste escolhido (spec 017, E7): a pessoa confere data, descrição e
 * valor antes de continuar, sem precisar entender cada seletor de coluna.
 */
object PreviaDaImportacao {
    const val LINHAS = 3

    /** Até [LINHAS] linhas de dados não vazias da [aba], interpretadas com o [mapa]. */
    fun linhas(
        aba: AbaInspecionada,
        mapa: MapeamentoManual,
    ): List<ResultadoLinha> {
        if (!mapa.utilizavel) return emptyList()
        val parser = ParserLinha(mapa.mapeamento, mapa.conta ?: aba.nome, mapa.ordem, mapa.positivo)
        return aba.linhas
            .drop(mapa.primeiraLinhaDeDados)
            .asSequence()
            .map { linha -> parser.interpretar(linha.map { if (it.isBlank()) Celula.Vazia else Celula.Texto(it) }) }
            .filter { it != ResultadoLinha.Vazia }
            .take(LINHAS)
            .toList()
    }
}
