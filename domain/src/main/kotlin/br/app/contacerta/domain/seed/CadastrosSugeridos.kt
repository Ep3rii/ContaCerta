package br.app.contacerta.domain.seed

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Grupo

/** Cadastros da lista sugerida, prontos para gravar. Não contém lançamentos (FR-026). */
data class CadastrosSugeridos(
    val contas: List<Conta>,
    val grupos: List<Grupo>,
    val categorias: List<Categoria>,
)
