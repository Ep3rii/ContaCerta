package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.filter.TextoNormalizado

/** Campos de um lançamento reconhecidos nas colunas da planilha (contracts/file-formats.md). */
enum class CampoPlanilha {
    DATA,
    DESCRICAO,
    CONTA,
    CATEGORIA,
    SUBCATEGORIA,
    ENTRADA,
    SAIDA,
    TRANSF_ENTRADA,
    TRANSF_SAIDA,
    CONTA_VINCULADA,
    GRUPO,
}

/**
 * Regra I1 (FR-022): uma aba é válida se a **primeira linha** tem colunas chamadas "Data" e "Descrição";
 * as demais colunas são reconhecidas pelo nome normalizado (minúsculas, sem acentos, sem pontuação,
 * espaços colapsados). Colunas desconhecidas são ignoradas.
 */
class MapeamentoColunas private constructor(
    private val indices: Map<CampoPlanilha, Int>,
) {
    /** Índice da coluna do [campo] na linha, ou `null` se a planilha não tem essa coluna. */
    fun indice(campo: CampoPlanilha): Int? = indices[campo]

    /** Campos presentes na aba. */
    val campos: Set<CampoPlanilha> get() = indices.keys

    companion object {
        private val pontuacao = Regex("""[^\p{L}\p{N}]+""")

        private val nomes: Map<String, CampoPlanilha> =
            mapOf(
                "data" to CampoPlanilha.DATA,
                "descricao" to CampoPlanilha.DESCRICAO,
                "conta" to CampoPlanilha.CONTA,
                "categoria" to CampoPlanilha.CATEGORIA,
                "subcategoria" to CampoPlanilha.SUBCATEGORIA,
                "entrada" to CampoPlanilha.ENTRADA,
                "saida" to CampoPlanilha.SAIDA,
                "transf entrada" to CampoPlanilha.TRANSF_ENTRADA,
                "transferencia entrada" to CampoPlanilha.TRANSF_ENTRADA,
                "transf saida" to CampoPlanilha.TRANSF_SAIDA,
                "transferencia saida" to CampoPlanilha.TRANSF_SAIDA,
                "conta vinculada" to CampoPlanilha.CONTA_VINCULADA,
                "grupo" to CampoPlanilha.GRUPO,
                "grupo 50 30 20" to CampoPlanilha.GRUPO,
            )

        /** Nome de coluna normalizado: "Transf. Saída" → "transf saida"; "Grupo 50/30/20" → "grupo 50 30 20". */
        fun normalizarCabecalho(texto: String): String = TextoNormalizado.normalizar(texto).replace(pontuacao, " ").trim()

        /**
         * Mapeia o [cabecalho] (primeira linha da aba). Retorna `null` se faltar "Data" ou "Descrição" — a aba é
         * ignorada e listada no resumo. Se um nome se repetir, vale a primeira coluna.
         */
        fun deCabecalho(cabecalho: List<Celula>): MapeamentoColunas? {
            val indices = mutableMapOf<CampoPlanilha, Int>()
            cabecalho.forEachIndexed { i, celula ->
                val campo = nomes[normalizarCabecalho(celula.comoTexto())] ?: return@forEachIndexed
                indices.putIfAbsent(campo, i)
            }
            val valido = CampoPlanilha.DATA in indices && CampoPlanilha.DESCRICAO in indices
            return if (valido) MapeamentoColunas(indices) else null
        }
    }
}
