package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.filter.TextoNormalizado

/**
 * Regra I1 (FR-022, spec 009): as colunas são reconhecidas pelo nome normalizado (minúsculas, sem acentos, sem
 * pontuação, espaços colapsados), com os sinônimos em português e inglês de [SinonimosColunas]. Colunas desconhecidas
 * são ignoradas. [ingles] diz se o cabeçalho é em inglês, o que decide números e datas ambíguos.
 */
class MapeamentoColunas private constructor(
    private val indices: Map<CampoPlanilha, Int>,
    val ingles: Boolean,
) {
    /** Índice da coluna do [campo] na linha, ou `null` se a planilha não tem essa coluna. */
    fun indice(campo: CampoPlanilha): Int? = indices[campo]

    /** Campos presentes na aba. */
    val campos: Set<CampoPlanilha> get() = indices.keys

    /** `true` se a aba pode ser lida: tem a data e uma descrição ou uma coluna de valor. */
    val utilizavel: Boolean
        get() = CampoPlanilha.DATA in indices && (CampoPlanilha.DESCRICAO in indices || campos.any { it in CAMPOS_VALOR })

    /** Mesmo mapeamento, com a data na [coluna] (achada pelo conteúdo). */
    fun comDataNa(coluna: Int): MapeamentoColunas = MapeamentoColunas(indices + (CampoPlanilha.DATA to coluna), ingles)

    companion object {
        private val pontuacao = Regex("""[^\p{L}\p{N}]+""")
        private const val MINIMO_RECONHECIDAS = 2

        /** Campos que trazem valor. */
        val CAMPOS_VALOR =
            setOf(CampoPlanilha.ENTRADA, CampoPlanilha.SAIDA, CampoPlanilha.TRANSF_ENTRADA, CampoPlanilha.TRANSF_SAIDA, CampoPlanilha.VALOR)

        /** Nome de coluna normalizado: "Transf. Saída" → "transf saida"; "Grupo 50/30/20" → "grupo 50 30 20". */
        fun normalizarCabecalho(texto: String): String = TextoNormalizado.normalizar(texto).replace(pontuacao, " ").trim()

        /**
         * Lê a linha como um possível cabeçalho: precisa reconhecer pelo menos duas colunas. Se um campo se repete,
         * vale a primeira coluna. Não exige a data, que pode ser achada depois pelo conteúdo.
         */
        fun reconhecer(cabecalho: List<Celula>): MapeamentoColunas? {
            val indices = mutableMapOf<CampoPlanilha, Int>()
            var emIngles = 0
            cabecalho.forEachIndexed { i, celula ->
                val (campo, ingles) = SinonimosColunas.campo(normalizarCabecalho(celula.comoTexto())) ?: return@forEachIndexed
                if (indices.putIfAbsent(campo, i) == null && ingles) emIngles++
            }
            if (indices.size < MINIMO_RECONHECIDAS) return null
            return MapeamentoColunas(indices, ingles = emIngles * 2 > indices.size)
        }

        /** Mapeamento escolhido pela pessoa (spec 010): coluna → campo; se um campo se repete, vale a primeira coluna. */
        fun manual(
            colunas: Map<Int, CampoPlanilha>,
            ingles: Boolean,
        ): MapeamentoColunas =
            MapeamentoColunas(colunas.entries.sortedBy { it.key }.distinctBy { it.value }.associate { (i, c) -> c to i }, ingles)

        /** Mapeia o [cabecalho] e devolve `null` se a aba não puder ser lida só com ele (ver [utilizavel]). */
        fun deCabecalho(cabecalho: List<Celula>): MapeamentoColunas? = reconhecer(cabecalho)?.takeIf { it.utilizavel }
    }
}
