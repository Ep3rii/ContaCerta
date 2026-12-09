package br.app.contacerta.domain.importacao

import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.model.Money

/**
 * O que a pessoa corrigiu na revisão antes de importar (spec 011): [linhas] corrigidas (pela chave da linha) e trocas de
 * [categorias] e [contas] novas por outros nomes (nome no arquivo → nome usado). Cada mudança devolve uma cópia.
 */
data class Correcoes(
    val linhas: Map<String, LinhaCorrigida> = emptyMap(),
    val categorias: Map<String, String> = emptyMap(),
    val contas: Map<String, String> = emptyMap(),
) {
    /** Corrige a linha [chave]; `null` volta a ignorá-la. */
    fun comLinha(
        chave: String,
        correcao: LinhaCorrigida?,
    ): Correcoes = copy(linhas = if (correcao == null) linhas - chave else linhas + (chave to correcao))

    /** Usa [destino] no lugar da categoria [nome]; `null` cria a categoria com o nome do arquivo. */
    fun comCategoria(
        nome: String,
        destino: String?,
    ): Correcoes = copy(categorias = trocar(categorias, nome, destino))

    /** A mesma escolha para todas as [nomes]. */
    fun comTodasCategorias(
        nomes: List<String>,
        destino: String?,
    ): Correcoes = nomes.fold(this) { c, nome -> c.comCategoria(nome, destino) }

    /** Usa a conta [destino] no lugar da conta [nome]; `null` cria a conta com o nome do arquivo. */
    fun comConta(
        nome: String,
        destino: String?,
    ): Correcoes = copy(contas = trocar(contas, nome, destino))

    /** A [linha] com as trocas de categoria e conta. */
    fun aplicar(linha: LinhaImportada): LinhaImportada =
        linha.copy(
            categoria = buscar(categorias, linha.categoria) ?: linha.categoria,
            conta = buscar(contas, linha.conta) ?: linha.conta,
            contaVinculada = buscar(contas, linha.contaVinculada) ?: linha.contaVinculada,
        )

    /** A [linha] corrigida, ou `null` se a pessoa não a corrigiu. */
    fun corrigir(linha: LinhaComProblema): LinhaImportada? {
        val c = linhas[linha.chave] ?: return null
        return linha.rascunho.copy(
            data = c.data,
            entrada = if (c.saida) Money.ZERO else c.valor,
            saida = if (c.saida) c.valor else Money.ZERO,
        )
    }

    private companion object {
        fun trocar(
            mapa: Map<String, String>,
            nome: String,
            destino: String?,
        ): Map<String, String> {
            val sem = mapa.filterKeys { TextoNormalizado.normalizar(it) != TextoNormalizado.normalizar(nome) }
            return if (destino == null) sem else sem + (nome to destino)
        }

        fun buscar(
            mapa: Map<String, String>,
            nome: String,
        ): String? = mapa.entries.firstOrNull { TextoNormalizado.normalizar(it.key) == TextoNormalizado.normalizar(nome) }?.value
    }
}
