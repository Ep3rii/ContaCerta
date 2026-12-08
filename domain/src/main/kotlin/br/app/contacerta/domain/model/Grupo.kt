package br.app.contacerta.domain.model

import br.app.contacerta.domain.filter.TextoNormalizado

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
