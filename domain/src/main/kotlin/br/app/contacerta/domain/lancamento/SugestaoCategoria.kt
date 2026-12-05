package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.filter.TextoNormalizado
import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Id
import br.app.contacerta.domain.model.Lancamento

/** Classificação sugerida para um novo lançamento. */
data class Sugestao(
    val categoriaId: Id,
    val subcategoriaId: Id?,
    val grupoId: Id,
)

/**
 * Sugestão de categoria e grupo (FR-004): usa o lançamento mais recente cuja descrição normalizada seja
 * igual à digitada ou, se não houver, que comece com as mesmas 3 primeiras palavras. Transferências não
 * entram no histórico de sugestões.
 */
object SugestaoCategoria {
    private const val PALAVRAS_PREFIXO = 3

    /**
     * Sugestão para [descricao] a partir do [historico] (ordem indiferente; o mais recente por data vence).
     * Retorna `null` se a descrição normalizada for vazia ou nenhum lançamento casar.
     */
    fun sugerir(
        descricao: String,
        historico: List<Lancamento>,
    ): Sugestao? {
        val alvo = TextoNormalizado.normalizar(descricao)
        if (alvo.isEmpty()) return null
        val candidatos = historico.filter { !it.ehTransferencia }.sortedByDescending { it.data }
        val igual = candidatos.firstOrNull { it.descricaoNorm == alvo }
        val escolhido =
            igual ?: run {
                val prefixo = primeirasPalavras(alvo) ?: return null
                candidatos.firstOrNull { primeirasPalavras(it.descricaoNorm) == prefixo }
            }
        return escolhido?.let { Sugestao(it.categoriaId, it.subcategoriaId, it.grupoId) }
    }

    /** Grupo padrão de uma categoria, usado para pré-selecionar o grupo (US5-4). */
    fun grupoPadrao(categoria: Categoria): Id? = categoria.grupoPadraoId

    private fun primeirasPalavras(texto: String): List<String>? {
        val palavras = texto.split(' ')
        return if (palavras.size >= PALAVRAS_PREFIXO) palavras.take(PALAVRAS_PREFIXO) else null
    }
}
