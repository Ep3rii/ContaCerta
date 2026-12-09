package br.app.contacerta.domain.importacao

/**
 * Acha o cabeçalho de uma aba (spec 009): procura nas [LINHAS_PROCURADAS] primeiras linhas uma que reconheça colunas;
 * se a data não tem nome conhecido, procura a coluna cujas células das [LINHAS_AMOSTRA] linhas seguintes são todas
 * datas. A amostra também decide a [OrdemData] da aba.
 */
object DetectorDeCabecalho {
    /** Linhas do topo onde o cabeçalho é procurado (extratos têm título, logo e período antes). */
    const val LINHAS_PROCURADAS = 20

    /** Linhas depois do cabeçalho usadas para achar a data e a ordem de dia e mês. */
    const val LINHAS_AMOSTRA = 10

    /** Cabeçalho achado: o mapeamento, a ordem das datas e as linhas de dados, da primeira depois do cabeçalho. */
    class Resultado(
        val mapeamento: MapeamentoColunas,
        val linhaCabecalho: Int,
        val ordem: OrdemData,
        val linhas: Iterator<List<Celula>>,
    )

    /** Procura o cabeçalho no começo de [linhas]; `null` se a aba não pode ser lida. */
    fun detectar(linhas: Iterator<List<Celula>>): Resultado? {
        val inicio = ArrayList<List<Celula>>()
        while (inicio.size < LINHAS_PROCURADAS + LINHAS_AMOSTRA && linhas.hasNext()) inicio += linhas.next()
        val achado =
            (0 until minOf(LINHAS_PROCURADAS, inicio.size)).firstNotNullOfOrNull { i ->
                MapeamentoColunas.reconhecer(inicio[i])
                    ?.let { comData(it, amostra(inicio, i), inicio[i].size) }
                    ?.takeIf { it.utilizavel }
                    ?.let { i to it }
            } ?: return null
        val (i, mapeamento) = achado
        val coluna = mapeamento.indice(CampoPlanilha.DATA)!!
        val textos = amostra(inicio, i).mapNotNull { (it.getOrNull(coluna) as? Celula.Texto)?.valor }
        val resto = inicio.subList(i + 1, inicio.size).asSequence() + generateSequence { if (linhas.hasNext()) linhas.next() else null }
        return Resultado(mapeamento, i, OrdemData.detectar(textos, mapeamento.ingles), resto.iterator())
    }

    private fun amostra(
        inicio: List<List<Celula>>,
        cabecalho: Int,
    ): List<List<Celula>> = inicio.subList(cabecalho + 1, minOf(inicio.size, cabecalho + 1 + LINHAS_AMOSTRA))

    /** O [mapeamento] com a data; sem coluna de data pelo nome, a primeira coluna livre em que a amostra toda é data. */
    private fun comData(
        mapeamento: MapeamentoColunas,
        amostra: List<List<Celula>>,
        colunas: Int,
    ): MapeamentoColunas {
        if (CampoPlanilha.DATA in mapeamento.campos) return mapeamento
        val ocupadas = mapeamento.campos.mapNotNull { mapeamento.indice(it) }.toSet()
        val coluna = colunaDeDatas(amostra, ocupadas, colunas)
        return coluna?.let(mapeamento::comDataNa) ?: mapeamento
    }

    /** Primeira coluna fora de [ocupadas] em que as células preenchidas da [amostra] são todas datas. */
    fun colunaDeDatas(
        amostra: List<List<Celula>>,
        ocupadas: Set<Int>,
        colunas: Int = 0,
    ): Int? {
        val largura = maxOf(colunas, amostra.maxOfOrNull { it.size } ?: 0)
        return (0 until largura).firstOrNull { j ->
            val celulas = amostra.mapNotNull { it.getOrNull(j) }.filterNot { it.estaVazia() }
            j !in ocupadas && celulas.isNotEmpty() && celulas.all { pareceData(it) }
        }
    }

    /** Data em texto ou célula de data; números puros não contam, para não confundir valores com datas. */
    private fun pareceData(celula: Celula): Boolean =
        when (celula) {
            is Celula.Data -> true
            is Celula.Texto ->
                DataFlexivel.interpretar(celula.valor, OrdemData.DIA_MES) != null ||
                    DataFlexivel.interpretar(celula.valor, OrdemData.MES_DIA) != null
            else -> false
        }
}
