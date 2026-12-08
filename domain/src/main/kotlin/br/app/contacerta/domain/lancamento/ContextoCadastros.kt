package br.app.contacerta.domain.lancamento

import br.app.contacerta.domain.model.Categoria
import br.app.contacerta.domain.model.Conta
import br.app.contacerta.domain.model.Subcategoria

/** Cadastros ativos usados para validar e montar lançamentos. */
data class ContextoCadastros(
    val contas: List<Conta>,
    val categorias: List<Categoria>,
    val subcategorias: List<Subcategoria>,
)
