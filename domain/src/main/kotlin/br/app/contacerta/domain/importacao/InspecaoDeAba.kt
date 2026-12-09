package br.app.contacerta.domain.importacao

/**
 * Lê o começo de uma aba e decide se o app tem certeza de como importá-la (spec 010). Sem cabeçalho reconhecido, a
 * linha de títulos sugerida é a primeira com duas ou mais células preenchidas.
 */
object InspecaoDeAba {
    private const val LINHAS = DetectorDeCabecalho.LINHAS_PROCURADAS + DetectorDeCabecalho.LINHAS_AMOSTRA
    private const val MINIMO_PREENCHIDAS = 2

    /** Inspeciona a [aba]; `null` se ela não tem nenhuma célula preenchida no começo. */
    fun inspecionar(aba: AbaPlanilha): AbaInspecionada? {
        val inicio = aba.linhas.take(LINHAS).toList()
        if (inicio.all { linha -> linha.all { it.estaVazia() } }) return null
        val textos = inicio.map { linha -> linha.map { it.comoTexto() } }
        val detectado = DetectorDeCabecalho.detectar(inicio.iterator())
        if (detectado != null) {
            val m = detectado.mapeamento
            val sugerido =
                MapeamentoManual(
                    linhaCabecalho = detectado.linhaCabecalho,
                    colunas = m.campos.associateBy { m.indice(it)!! },
                    ordem = detectado.ordem,
                    ingles = m.ingles,
                )
            return AbaInspecionada(aba.nome, textos, sugerido, if (sentidoIncerto(sugerido, inicio)) DuvidaDaAba.SENTIDO_DO_VALOR else null)
        }
        val cabecalho = inicio.indexOfFirst { linha -> linha.count { !it.estaVazia() } >= MINIMO_PREENCHIDAS }.coerceAtLeast(0)
        val dados = inicio.drop(cabecalho + 1)
        val parcial = MapeamentoColunas.reconhecer(inicio[cabecalho])
        val colunas = parcial?.let { p -> p.campos.associateBy { p.indice(it)!! } }.orEmpty().toMutableMap()
        if (CampoPlanilha.DATA !in colunas.values) {
            DetectorDeCabecalho.colunaDeDatas(dados, colunas.keys)?.let { colunas[it] = CampoPlanilha.DATA }
        }
        val sugerido = MapeamentoManual(cabecalho, colunas, ingles = parcial?.ingles == true)
        return AbaInspecionada(aba.nome, textos, sugerido, DuvidaDaAba.SEM_CABECALHO)
    }

    /** Coluna de valor única cujos exemplos não têm sinal negativo, D/C nem coluna de tipo. */
    private fun sentidoIncerto(
        m: MapeamentoManual,
        inicio: List<List<Celula>>,
    ): Boolean {
        if (!m.temValorUnico || CampoPlanilha.TIPO in m.colunas.values) return false
        val coluna = m.colunas.entries.first { it.value == CampoPlanilha.VALOR }.key
        val valores =
            inicio.drop(m.primeiraLinhaDeDados).mapNotNull { linha ->
                when (val c = linha.getOrNull(coluna)) {
                    is Celula.Numero -> c.valor
                    is Celula.Texto -> ValorFlexivel.interpretar(c.valor, m.ingles)?.cents?.toDouble()
                    else -> null
                }
            }
        val comSufixo =
            inicio.any { linha ->
                (linha.getOrNull(coluna) as? Celula.Texto)?.valor?.trim()?.lastOrNull()?.uppercaseChar() in
                    setOf('D', 'C')
            }
        return valores.isNotEmpty() && valores.none { it < 0 } && !comSufixo
    }
}
