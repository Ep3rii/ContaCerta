package br.app.contacerta.domain.model

/**
 * Metas da regra 50/30/20 (data-model.md › Configurações sincronizadas). A soma deve ser 100. Cada faixa pode ter um
 * nome escolhido pela pessoa (spec 008); `null` usa o nome padrão.
 */
data class ConfigUsuario(
    val metaNecessidadesPct: Int = 50,
    val metaDesejosPct: Int = 30,
    val metaFuturoPct: Int = 20,
    val nomeNecessidades: String? = null,
    val nomeDesejos: String? = null,
    val nomeFuturo: String? = null,
) {
    val valida: Boolean
        get() =
            listOf(metaNecessidadesPct, metaDesejosPct, metaFuturoPct).all { it in 0..100 } &&
                metaNecessidadesPct + metaDesejosPct + metaFuturoPct == 100 &&
                listOfNotNull(nomeNecessidades, nomeDesejos, nomeFuturo).all { it.isNotBlank() && it.length <= NOME_MAX }

    /** Nome escolhido para a [faixa], ou `null` para o padrão. */
    fun nome(faixa: FaixaRegra): String? =
        when (faixa) {
            FaixaRegra.NECESSIDADES -> nomeNecessidades
            FaixaRegra.DESEJOS -> nomeDesejos
            FaixaRegra.FUTURO -> nomeFuturo
            FaixaRegra.NENHUMA -> null
        }

    companion object {
        /** Tamanho máximo do nome de uma faixa. */
        const val NOME_MAX = 20

        /** Nome digitado pronto para gravar: sem espaços nas pontas, até [NOME_MAX]; vazio vira `null` (padrão). */
        fun limparNome(texto: String): String? = texto.trim().take(NOME_MAX).trim().ifEmpty { null }
    }
}
