package br.app.contacerta.domain.model

import br.app.contacerta.domain.filter.TextoNormalizado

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
