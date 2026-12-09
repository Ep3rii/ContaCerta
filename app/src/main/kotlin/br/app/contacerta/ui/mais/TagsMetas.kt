package br.app.contacerta.ui.mais

import br.app.contacerta.domain.model.FaixaRegra

/** Identificadores da tela de metas para testes de UI. */
object TagsMetas {
    const val SALVAR = "metas_salvar"
    const val SOMA = "metas_soma"
    const val PADRAO = "metas_padrao"

    fun campo(f: FaixaRegra): String = "metas_${f.name}"

    fun nome(f: FaixaRegra): String = "metas_nome_${f.name}"
}
