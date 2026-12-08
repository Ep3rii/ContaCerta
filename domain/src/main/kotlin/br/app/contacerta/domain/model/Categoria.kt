package br.app.contacerta.domain.model

import br.app.contacerta.domain.filter.TextoNormalizado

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
