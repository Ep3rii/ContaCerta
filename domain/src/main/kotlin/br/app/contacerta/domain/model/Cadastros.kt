package br.app.contacerta.domain.model

import br.app.contacerta.domain.filter.TextoNormalizado

/** Identificador UUID gerado no aparelho (data-model.md › Convenções). */
typealias Id = String

/** Tipo da conta (data-model.md `Conta.tipo`). */
enum class TipoConta { CORRENTE, POUPANCA, INVESTIMENTO, CARTEIRA, CARTAO_OUTROS }

/** Faixa da regra 50/30/20 a que um grupo pertence (data-model.md `Grupo.faixa`). */
enum class FaixaRegra { NECESSIDADES, DESEJOS, FUTURO, NENHUMA }

/** Tipo da categoria; define em quais lançamentos ela aparece no formulário (data-model.md `Categoria.tipo`). */
enum class TipoCategoria { RECEITA, DESPESA, TRANSFERENCIA, AMBOS }

/**
 * Conta bancária, carteira ou cartão (data-model.md › Conta).
 * `nome` tem de 1 a 60 caracteres; `saldoInicial` pode ser negativo.
 */
data class Conta(
    val id: Id,
    val nome: String,
    val tipo: TipoConta,
    val saldoInicial: Money = Money.ZERO,
    val cor: Int,
    val icone: String,
    val arquivada: Boolean = false,
    val ordem: Int = 0,
) {
    val nomeNorm: String get() = TextoNormalizado.normalizar(nome)

    companion object {
        const val NOME_MAX = 60
    }
}

/** Grupo de análise (data-model.md › Grupo). `nome` tem de 1 a 40 caracteres. */
data class Grupo(
    val id: Id,
    val nome: String,
    val faixa: FaixaRegra,
    val arquivado: Boolean = false,
    val ordem: Int = 0,
) {
    val nomeNorm: String get() = TextoNormalizado.normalizar(nome)

    companion object {
        const val NOME_MAX = 40
    }
}

/** Categoria de lançamento (data-model.md › Categoria). `nome` tem de 1 a 60 caracteres. */
data class Categoria(
    val id: Id,
    val nome: String,
    val tipo: TipoCategoria,
    val grupoPadraoId: Id? = null,
    val arquivada: Boolean = false,
    val ordem: Int = 0,
) {
    val nomeNorm: String get() = TextoNormalizado.normalizar(nome)

    companion object {
        const val NOME_MAX = 60
    }
}

/** Subcategoria, única por categoria (data-model.md › Subcategoria). */
data class Subcategoria(
    val id: Id,
    val categoriaId: Id,
    val nome: String,
    val arquivada: Boolean = false,
) {
    val nomeNorm: String get() = TextoNormalizado.normalizar(nome)

    companion object {
        const val NOME_MAX = 60
    }
}

/** Metas da regra 50/30/20 (data-model.md › Configurações sincronizadas). A soma deve ser 100. */
data class ConfigUsuario(
    val metaNecessidadesPct: Int = 50,
    val metaDesejosPct: Int = 30,
    val metaFuturoPct: Int = 20,
) {
    val valida: Boolean
        get() =
            listOf(metaNecessidadesPct, metaDesejosPct, metaFuturoPct).all { it in 0..100 } &&
                metaNecessidadesPct + metaDesejosPct + metaFuturoPct == 100
}
