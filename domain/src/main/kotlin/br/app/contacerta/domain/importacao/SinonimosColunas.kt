package br.app.contacerta.domain.importacao

/**
 * Nomes de coluna reconhecidos, já normalizados (minúsculas, sem acentos e com a pontuação virando espaço), em
 * português e em inglês (spec 009). Os nomes do próprio app vêm primeiro.
 */
object SinonimosColunas {
    private val portugues: Map<CampoPlanilha, List<String>> =
        mapOf(
            CampoPlanilha.DATA to
                listOf(
                    "data",
                    "data lancamento",
                    "data do lancamento",
                    "data da transacao",
                    "data movimento",
                    "data mov",
                    "dt",
                    "dt lancamento",
                    "dt movimento",
                    "data da compra",
                    "data compra",
                    "data pagamento",
                ),
            CampoPlanilha.DESCRICAO to
                listOf(
                    "descricao",
                    "historico",
                    "lancamento",
                    "estabelecimento",
                    "detalhes",
                    "detalhe",
                    "titulo",
                    "descricao do lancamento",
                    "favorecido",
                    "observacao do lancamento",
                ),
            CampoPlanilha.CONTA to listOf("conta", "banco", "nome da conta", "instituicao"),
            CampoPlanilha.CATEGORIA to listOf("categoria"),
            CampoPlanilha.SUBCATEGORIA to listOf("subcategoria"),
            CampoPlanilha.ENTRADA to listOf("entrada", "credito", "receita", "entradas", "creditos", "valor credito"),
            CampoPlanilha.SAIDA to listOf("saida", "debito", "despesa", "saidas", "debitos", "valor debito"),
            CampoPlanilha.TRANSF_ENTRADA to listOf("transf entrada", "transferencia entrada"),
            CampoPlanilha.TRANSF_SAIDA to listOf("transf saida", "transferencia saida"),
            CampoPlanilha.CONTA_VINCULADA to listOf("conta vinculada"),
            CampoPlanilha.GRUPO to listOf("grupo", "grupo 50 30 20"),
            CampoPlanilha.VALOR to listOf("valor", "valor r", "montante", "quantia", "valor da transacao", "valor lancamento"),
            CampoPlanilha.TIPO to listOf("tipo", "natureza", "d c", "c d", "debito credito", "credito debito", "tipo de lancamento"),
        )

    private val ingles: Map<CampoPlanilha, List<String>> =
        mapOf(
            CampoPlanilha.DATA to
                listOf("date", "transaction date", "posted date", "posting date", "booking date", "value date", "trans date"),
            CampoPlanilha.DESCRICAO to
                listOf("description", "details", "payee", "merchant", "memo", "title", "narrative", "transaction description", "name"),
            CampoPlanilha.CONTA to listOf("account", "account name", "bank"),
            CampoPlanilha.CATEGORIA to listOf("category"),
            CampoPlanilha.SUBCATEGORIA to listOf("subcategory", "sub category"),
            CampoPlanilha.ENTRADA to listOf("credit", "credits", "income", "deposit", "deposits", "inflow", "money in", "paid in"),
            CampoPlanilha.SAIDA to
                listOf("debit", "debits", "expense", "expenses", "withdrawal", "withdrawals", "outflow", "money out", "paid out"),
            CampoPlanilha.TRANSF_ENTRADA to listOf("transfer in"),
            CampoPlanilha.TRANSF_SAIDA to listOf("transfer out"),
            CampoPlanilha.CONTA_VINCULADA to listOf("linked account"),
            CampoPlanilha.GRUPO to listOf("group"),
            CampoPlanilha.VALOR to listOf("amount", "value", "transaction amount", "amount usd", "amount brl"),
            CampoPlanilha.TIPO to listOf("type", "transaction type", "dr cr", "cr dr", "debit credit", "credit debit"),
        )

    private val porNome: Map<String, Pair<CampoPlanilha, Boolean>> =
        portugues.flatMap { (campo, nomes) -> nomes.map { it to (campo to false) } }.toMap() +
            ingles.flatMap { (campo, nomes) -> nomes.map { it to (campo to true) } }.toMap()

    /** Campo do [nomeNormalizado] e se o nome é em inglês, ou `null` se a coluna não é reconhecida. */
    fun campo(nomeNormalizado: String): Pair<CampoPlanilha, Boolean>? = porNome[nomeNormalizado]
}
